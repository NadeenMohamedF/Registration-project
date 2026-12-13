package com.uni.schedule.service;

import com.uni.schedule.aop.Audited;
import com.uni.schedule.common.ApiException;
import com.uni.schedule.dto.Dtos.*;
import com.uni.schedule.model.*;
import com.uni.schedule.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class TermService {
    private final TermRepository terms;
    private final RegistrationWindowRepository windows;

    public TermService(TermRepository terms, RegistrationWindowRepository windows) {
        this.terms = terms;
        this.windows = windows;
    }

    @Audited("create-term")
    @Transactional
    public TermResponse create(TermRequest r) {
        if (terms.existsByName(r.name())) throw ApiException.conflict("Term name already exists");
        Term t = new Term();
        apply(t, r);
        return toDto(terms.save(t));
    }

    @Audited("update-term")
    @Transactional
    public TermResponse update(Long id, TermRequest r) {
        Term t = find(id);
        if (!t.getName().equals(r.name()) && terms.existsByName(r.name())) throw ApiException.conflict("Term name already exists");
        apply(t, r);
        return toDto(terms.save(t));
    }

    private void apply(Term t, TermRequest r) {
        if (!r.endDate().isAfter(r.startDate())) throw ApiException.badRequest("endDate must be after startDate");
        if (r.dropDeadline().isBefore(r.registrationDeadline())) throw ApiException.badRequest("dropDeadline must not be before registrationDeadline");
        if (r.groupChangeDeadline().isBefore(r.registrationDeadline())) throw ApiException.badRequest("groupChangeDeadline must not be before registrationDeadline");
        t.setName(r.name());
        t.setStartDate(r.startDate());
        t.setEndDate(r.endDate());
        t.setRegistrationDeadline(r.registrationDeadline());
        t.setDropDeadline(r.dropDeadline());
        t.setGroupChangeDeadline(r.groupChangeDeadline());
    }

    @Audited("change-term-status")
    @Transactional
    public TermResponse changeStatus(Long id, TermStatus next) {
        Term t = find(id);
        if (next.ordinal() != t.getStatus().ordinal() + 1) {
            throw ApiException.conflict("Illegal status change " + t.getStatus() + " -> " + next + " (terms move one step forward)");
        }
        t.setStatus(next);
        return toDto(terms.save(t));
    }

    public TermResponse get(Long id) { return toDto(find(id)); }

    public List<TermResponse> list() { return terms.findAll().stream().map(this::toDto).toList(); }


    public TermResponse current() {
        List<Term> open = terms.findByStatusIn(List.of(TermStatus.REGISTRATION, TermStatus.RUNNING, TermStatus.EXAMS));
        return open.stream().min((a, b) -> a.getStatus().compareTo(b.getStatus())).map(this::toDto)
                .orElseThrow(() -> ApiException.notFound("No active term"));
    }

    @Audited("create-registration-window")
    @Transactional
    public WindowResponse createWindow(WindowRequest r) {
        find(r.termId());
        if (!r.closesAt().isAfter(r.opensAt())) throw ApiException.badRequest("closesAt must be after opensAt");
        if (windows.existsByTermIdAndLevel(r.termId(), r.level())) throw ApiException.conflict("Window for this level already exists in the term");
        RegistrationWindow w = new RegistrationWindow();
        w.setTermId(r.termId());
        w.setLevel(r.level());
        w.setOpensAt(r.opensAt());
        w.setClosesAt(r.closesAt());
        return toDto(windows.save(w));
    }

    public List<WindowResponse> listWindows(Long termId) {
        return windows.findByTermIdOrderByLevelAsc(termId).stream().map(this::toDto).toList();
    }

    @Transactional
    public void deleteWindow(Long id) {
        if (!windows.existsById(id)) throw ApiException.notFound("Window not found");
        windows.deleteById(id);
    }

    Term find(Long id) { return terms.findById(id).orElseThrow(() -> ApiException.notFound("Term " + id + " not found")); }

    private TermResponse toDto(Term t) {
        return new TermResponse(t.getId(), t.getName(), t.getStatus(), t.getStartDate(), t.getEndDate(),
                t.getRegistrationDeadline(), t.getDropDeadline(), t.getGroupChangeDeadline());
    }

    private WindowResponse toDto(RegistrationWindow w) {
        return new WindowResponse(w.getId(), w.getTermId(), w.getLevel(), w.getOpensAt(), w.getClosesAt());
    }
}
