package com.uni.fee.service;

import com.uni.fee.aop.Audited;
import com.uni.fee.aop.LogExecutionTime;
import com.uni.fee.common.ApiException;
import com.uni.fee.client.ScheduleClient;
import java.time.LocalDate;
import com.uni.fee.dto.Dtos.*;
import com.uni.fee.model.*;
import com.uni.fee.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

/** Fee policies per batch, invoices for ENROLLED courses, simulated payments. */
@Service
public class FeeService {
    private final FeePolicyRepository policies;
    private final InvoiceRepository invoices;
    private final StudentCreditRepository credits;
    private final PaymentRepository payments;
    private final ScheduleClient schedule;

    public FeeService(FeePolicyRepository policies, InvoiceRepository invoices, StudentCreditRepository credits,
                      PaymentRepository payments, ScheduleClient schedule) {
        this.schedule = schedule;
        this.policies = policies;
        this.invoices = invoices;
        this.credits = credits;
        this.payments = payments;
    }

    // ---- policies ---------------------------------------------------------------------------

    @Audited("create-fee-policy")
    @Transactional
    public PolicyResponse createPolicy(PolicyRequest r) {
        if (policies.findByStudySystemAndAdmissionYear(r.studySystem(), r.admissionYear()).isPresent()) {
            throw ApiException.conflict("A policy for this batch and study system already exists");
        }
        checkBatchOrder(null, r);
        FeePolicy p = new FeePolicy();
        apply(p, r);
        return toDto(policies.save(p));
    }

    @Audited("update-fee-policy")
    @Transactional
    public PolicyResponse updatePolicy(Long id, PolicyRequest r) {
        FeePolicy p = policies.findById(id).orElseThrow(() -> ApiException.notFound("Policy not found"));
        if (!p.getStudySystem().equals(r.studySystem()) || p.getAdmissionYear() != r.admissionYear()) {
            throw ApiException.badRequest("Study system and admission year of a policy cannot be changed");
        }
        checkBatchOrder(id, r);
        apply(p, r);
        return toDto(policies.save(p));
    }

    public List<PolicyResponse> listPolicies() {
        return policies.findAll().stream().sorted(Comparator.comparing(FeePolicy::getStudySystem).thenComparing(FeePolicy::getAdmissionYear))
                .map(this::toDto).toList();
    }

    /** Business rule: a newer admission batch pays a higher unit price than an older batch of the same system. */
    private void checkBatchOrder(Long selfId, PolicyRequest r) {
        for (FeePolicy o : policies.findByStudySystem(r.studySystem())) {
            if (o.getId().equals(selfId)) continue;
            if (o.getAdmissionYear() < r.admissionYear() && o.getUnitRate().compareTo(r.unitRate()) >= 0) {
                throw ApiException.badRequest("Batch " + r.admissionYear() + " must pay more per unit than older batch " + o.getAdmissionYear());
            }
            if (o.getAdmissionYear() > r.admissionYear() && o.getUnitRate().compareTo(r.unitRate()) <= 0) {
                throw ApiException.badRequest("Batch " + r.admissionYear() + " must pay less per unit than newer batch " + o.getAdmissionYear());
            }
        }
    }

    private void apply(FeePolicy p, PolicyRequest r) {
        p.setStudySystem(r.studySystem());
        p.setAdmissionYear(r.admissionYear());
        p.setUnitRate(r.unitRate());
        p.setStudyExpenses(r.studyExpenses());
        p.setBookFee(r.bookFee());
    }

    // ---- invoice sync (called by registration-service after every change of ENROLLED courses) ----

    @Audited("sync-invoice")
    @LogExecutionTime
    @Transactional
    public InvoiceResponse sync(SyncRequest r) {
        FeePolicy policy = policies.findByStudySystemAndAdmissionYear(r.studySystem(), r.admissionYear())
                .orElseThrow(() -> ApiException.conflict("No fee policy defined for batch " + r.admissionYear() + " (" + r.studySystem() + ")"));
        Invoice inv = invoices.findByStudentIdAndTermId(r.studentId(), r.termId()).orElseGet(() -> {
            Invoice n = new Invoice();
            n.setStudentId(r.studentId());
            n.setTermId(r.termId());
            return n;
        });
        inv.setStudySystem(r.studySystem());
        inv.setAdmissionYear(r.admissionYear());
        inv.getLines().clear();
        BigDecimal tuition = BigDecimal.ZERO;
        for (CourseItem c : r.courses()) {
            int units = "MAINSTREAM".equals(r.studySystem()) ? 1 : c.credits();
            BigDecimal amount = policy.getUnitRate().multiply(BigDecimal.valueOf(units));
            InvoiceLine l = new InvoiceLine();
            l.setCourseId(c.courseId());
            l.setCourseCode(c.courseCode());
            l.setUnits(units);
            l.setUnitRate(policy.getUnitRate());
            l.setAmount(amount);
            inv.getLines().add(l);
            tuition = tuition.add(amount);
        }
        boolean hasCourses = !r.courses().isEmpty();
        inv.setTuition(tuition);
        inv.setStudyExpenses(hasCourses ? policy.getStudyExpenses() : BigDecimal.ZERO);
        inv.setBookFee(hasCourses ? policy.getBookFee() : BigDecimal.ZERO);
        inv.setTotal(tuition.add(inv.getStudyExpenses()).add(inv.getBookFee()));

        StudentCredit credit = credits.findById(r.studentId()).orElseGet(() -> {
            StudentCredit c = new StudentCredit();
            c.setStudentId(r.studentId());
            return c;
        });
        // Dropped courses: money already paid above the new total becomes credit.
        if (inv.getPaid().compareTo(inv.getTotal()) > 0) {
            credit.setBalance(credit.getBalance().add(inv.getPaid().subtract(inv.getTotal())));
            inv.setPaid(inv.getTotal());
        }
        // New balance due: use available credit first.
        BigDecimal due = inv.outstanding();
        if (due.signum() > 0 && credit.getBalance().signum() > 0) {
            BigDecimal use = due.min(credit.getBalance());
            inv.setPaid(inv.getPaid().add(use));
            credit.setBalance(credit.getBalance().subtract(use));
        }
        credits.save(credit);
        return toDto(invoices.save(inv));
    }

    // ---- reads ------------------------------------------------------------------------------

    public List<InvoiceResponse> invoicesOf(Long studentId) {
        return invoices.findByStudentIdOrderByIdAsc(studentId).stream().map(this::toDto).toList();
    }

    public BalanceResponse balance(Long studentId) {
        BigDecimal out = invoices.findByStudentIdOrderByIdAsc(studentId).stream()
                .map(Invoice::outstanding).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal credit = credits.findById(studentId).map(StudentCredit::getBalance).orElse(BigDecimal.ZERO);
        return new BalanceResponse(studentId, out, credit);
    }

    /** Used before registration: unpaid invoices from earlier terms block registering, and the batch needs a policy. */
    public RegistrationStatus registrationStatus(Long studentId, Long termId, String studySystem, Integer admissionYear) {
        Map<Long, LocalDate> starts = new HashMap<>();
        for (ScheduleClient.Term term : schedule.terms()) starts.put(term.id(), term.startDate());
        LocalDate start = starts.get(termId);
        if (start == null) throw ApiException.notFound("Term not found");
        BigDecimal previous = BigDecimal.ZERO;
        for (Invoice invoice : invoices.findByStudentIdOrderByIdAsc(studentId)) {
            if (invoice.outstanding().signum() <= 0) continue;
            LocalDate billed = starts.get(invoice.getTermId());
            if (billed == null) throw ApiException.conflict("Unknown term on invoice " + invoice.getId());
            if (billed.isBefore(start)) previous = previous.add(invoice.outstanding());
        }
        boolean policy = policies.findByStudySystemAndAdmissionYear(studySystem, admissionYear).isPresent();
        return new RegistrationStatus(studentId, previous, policy);
    }

    /** Fee-verified exam seating: a student has "settled" a term when their invoice for it is fully paid. */
    public PaidStatusResponse paidStatus(PaidStatusRequest r) {
        Map<Long, Boolean> result = new LinkedHashMap<>();
        r.studentIds().forEach(id -> result.put(id, false));
        invoices.findByTermIdAndStudentIdIn(r.termId(), r.studentIds())
                .forEach(i -> result.put(i.getStudentId(), i.isSettled()));
        return new PaidStatusResponse(r.termId(), result);
    }

    // ---- payments ---------------------------------------------------------------------------

    /** Simulated payment: applied to the oldest unpaid invoice first; any rest becomes credit. */
    @Audited("make-payment")
    @LogExecutionTime
    @Transactional
    public PaymentResponse pay(Long studentId, BigDecimal amount) {
        BigDecimal left = amount;
        StringBuilder alloc = new StringBuilder();
        for (Invoice i : invoices.findByStudentIdOrderByIdAsc(studentId)) {
            if (left.signum() <= 0) break;
            BigDecimal due = i.outstanding();
            if (due.signum() <= 0) continue;
            BigDecimal use = due.min(left);
            i.setPaid(i.getPaid().add(use));
            invoices.save(i);
            left = left.subtract(use);
            alloc.append("invoice ").append(i.getId()).append(": ").append(use).append("; ");
        }
        if (left.signum() > 0) {
            StudentCredit c = credits.findById(studentId).orElseGet(() -> {
                StudentCredit n = new StudentCredit();
                n.setStudentId(studentId);
                return n;
            });
            c.setBalance(c.getBalance().add(left));
            credits.save(c);
            alloc.append("credit: ").append(left);
        }
        Payment p = new Payment();
        p.setStudentId(studentId);
        p.setAmount(amount);
        p.setAllocation(alloc.toString().trim());
        payments.save(p);
        return new PaymentResponse(p.getId(), p.getAmount(), p.getAllocation(), p.getPaidAt());
    }

    public List<PaymentResponse> paymentsOf(Long studentId) {
        return payments.findByStudentIdOrderByIdDesc(studentId).stream()
                .map(p -> new PaymentResponse(p.getId(), p.getAmount(), p.getAllocation(), p.getPaidAt())).toList();
    }

    // ---- mapping ----------------------------------------------------------------------------

    private PolicyResponse toDto(FeePolicy p) {
        return new PolicyResponse(p.getId(), p.getStudySystem(), p.unitType(), p.getAdmissionYear(), p.getUnitRate(),
                p.getStudyExpenses(), p.getBookFee());
    }

    private InvoiceResponse toDto(Invoice i) {
        return new InvoiceResponse(i.getId(), i.getStudentId(), i.getTermId(),
                "MAINSTREAM".equals(i.getStudySystem()) ? "PER_COURSE" : "PER_HOUR", i.getTuition(), i.getStudyExpenses(),
                i.getBookFee(), i.getTotal(), i.getPaid(), i.outstanding(), i.status(),
                i.getLines().stream().map(l -> new LineResponse(l.getCourseId(), l.getCourseCode(), l.getUnits(), l.getUnitRate(), l.getAmount())).toList());
    }
}
