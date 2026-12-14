package com.uni.schedule.service;

import com.uni.schedule.aop.Audited;
import com.uni.schedule.aop.LogExecutionTime;
import com.uni.schedule.client.CourseClient;
import com.uni.schedule.client.FeeClient;
import com.uni.schedule.client.RegistrationClient;
import com.uni.schedule.common.ApiException;
import com.uni.schedule.dto.Dtos.*;
import com.uni.schedule.model.*;
import com.uni.schedule.repository.*;
import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ExamService {
    private final ExamRepository exams;
    private final ExamHallRepository halls;
    private final ExamSeatRepository seats;
    private final TermRepository terms;
    private final CourseClient courses;
    private final RegistrationClient registration;
    private final FeeClient fees;

    public ExamService(ExamRepository exams, ExamHallRepository halls, ExamSeatRepository seats, TermRepository terms,
                       CourseClient courses, RegistrationClient registration, FeeClient fees) {
        this.exams = exams;
        this.halls = halls;
        this.seats = seats;
        this.terms = terms;
        this.courses = courses;
        this.registration = registration;
        this.fees = fees;
    }

    @Audited("create-exam-hall")
    @Transactional
    public HallResponse createHall(HallRequest r) {
        if (halls.existsByName(r.name())) throw ApiException.conflict("Hall name already exists");
        ExamHall h = new ExamHall();
        h.setName(r.name());
        h.setCapacity(r.capacity());
        halls.save(h);
        return new HallResponse(h.getId(), h.getName(), h.getCapacity());
    }

    public List<HallResponse> listHalls() {
        return halls.findAll().stream().map(h -> new HallResponse(h.getId(), h.getName(), h.getCapacity())).toList();
    }

    @Audited("create-exam")
    @Transactional
    public ExamResponse createExam(ExamRequest r) {
        if (!r.endTime().isAfter(r.startTime())) throw ApiException.badRequest("endTime must be after startTime");
        terms.findById(r.termId()).orElseThrow(() -> ApiException.notFound("Term not found"));
        if (exams.existsByTermIdAndCourseId(r.termId(), r.courseId())) throw ApiException.conflict("This course already has an exam in the term");
        CourseClient.CourseView c;
        try {
            c = courses.getCourse(r.courseId());
        } catch (FeignException.NotFound e) {
            throw ApiException.notFound("Course " + r.courseId() + " not found");
        }
        Exam e = new Exam();
        e.setTermId(r.termId());
        e.setCourseId(r.courseId());
        e.setCourseCode(c.code());
        e.setExamDate(r.examDate());
        e.setStartTime(r.startTime());
        e.setEndTime(r.endTime());
        return toDto(exams.save(e));
    }

    public List<ExamResponse> listExams(Long termId) {
        return (termId == null ? exams.findAll() : exams.findByTermId(termId)).stream().map(this::toDto).toList();
    }


    @Audited("allocate-exam-seats")
    @LogExecutionTime
    @Transactional
    public List<SeatResponse> allocate(Long examId) {
        Exam exam = exams.findById(examId).orElseThrow(() -> ApiException.notFound("Exam not found"));
        List<Long> studentIds = registration.enrollments(exam.getTermId(), exam.getCourseId(), "ENROLLED").stream()
                .map(RegistrationClient.EnrollmentView::studentId).distinct().sorted().toList();
        if (studentIds.isEmpty()) throw ApiException.conflict("No enrolled students for this exam");
        Map<Long, Boolean> paid = fees.paidStatus(new FeeClient.PaidStatusRequest(exam.getTermId(), studentIds)).paid();


        Set<Long> busy = new HashSet<>();
        for (Exam other : exams.findByExamDate(exam.getExamDate())) {
            if (other.getId().equals(examId)) continue;
            boolean overlap = other.getStartTime().isBefore(exam.getEndTime()) && exam.getStartTime().isBefore(other.getEndTime());
            if (overlap) seats.findByExamId(other.getId()).forEach(s -> { if (s.getHallId() != null) busy.add(s.getHallId()); });
        }
        List<ExamHall> free = halls.findAll().stream().filter(h -> !busy.contains(h.getId()))
                .sorted(Comparator.comparing(ExamHall::getName)).toList();
        List<Long> payers = studentIds.stream().filter(id -> Boolean.TRUE.equals(paid.get(id))).toList();
        int capacity = free.stream().mapToInt(ExamHall::getCapacity).sum();
        if (payers.size() > capacity) {
            throw ApiException.conflict("Not enough hall capacity: " + payers.size() + " students, " + capacity + " seats available");
        }
        seats.deleteByExamId(examId);
        seats.flush();
        List<ExamSeat> result = new ArrayList<>();
        int hallIdx = 0, seatNo = 1;
        for (Long sid : payers) {
            while (seatNo > free.get(hallIdx).getCapacity()) { hallIdx++; seatNo = 1; }
            ExamSeat s = new ExamSeat();
            s.setExamId(examId);
            s.setStudentId(sid);
            s.setHallId(free.get(hallIdx).getId());
            s.setHallName(free.get(hallIdx).getName());
            s.setSeatNo(seatNo++);
            s.setStatus("ASSIGNED");
            result.add(s);
        }
        for (Long sid : studentIds) {
            if (Boolean.TRUE.equals(paid.get(sid))) continue;
            ExamSeat s = new ExamSeat();
            s.setExamId(examId);
            s.setStudentId(sid);
            s.setStatus("BLOCKED_UNPAID");
            result.add(s);
        }
        return seats.saveAll(result).stream().map(this::toDto).toList();
    }

    public List<SeatResponse> seatsOfExam(Long examId) {
        exams.findById(examId).orElseThrow(() -> ApiException.notFound("Exam not found"));
        return seats.findByExamId(examId).stream().map(this::toDto).toList();
    }

    public List<MySeatResponse> mySeats(Long studentId, Long termId) {
        List<MySeatResponse> out = new ArrayList<>();
        for (ExamSeat s : seats.findByStudentId(studentId)) {
            Exam e = exams.findById(s.getExamId()).orElse(null);
            if (e == null || (termId != null && !e.getTermId().equals(termId))) continue;
            out.add(new MySeatResponse(toDto(e), s.getStatus(), s.getHallName(), s.getSeatNo()));
        }
        return out;
    }

    private ExamResponse toDto(Exam e) {
        return new ExamResponse(e.getId(), e.getTermId(), e.getCourseId(), e.getCourseCode(), e.getExamDate(), e.getStartTime(), e.getEndTime());
    }

    private SeatResponse toDto(ExamSeat s) {
        return new SeatResponse(s.getId(), s.getExamId(), s.getStudentId(), s.getHallId(), s.getHallName(), s.getSeatNo(), s.getStatus());
    }
}
