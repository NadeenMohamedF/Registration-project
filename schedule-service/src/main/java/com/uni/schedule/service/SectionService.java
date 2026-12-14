package com.uni.schedule.service;

import com.uni.schedule.aop.Audited;
import com.uni.schedule.aop.LogExecutionTime;
import com.uni.schedule.client.CourseClient;
import com.uni.schedule.client.RegistrationClient;
import com.uni.schedule.common.ApiException;
import com.uni.schedule.dto.Dtos.*;
import com.uni.schedule.model.*;
import com.uni.schedule.repository.*;
import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;


@Service
public class SectionService {
    private final SectionRepository sections;
    private final TermRepository terms;
    private final CourseClient courses;
    private final RegistrationClient registration;

    public SectionService(SectionRepository sections, TermRepository terms, CourseClient courses, RegistrationClient registration) {
        this.registration = registration;
        this.sections = sections;
        this.terms = terms;
        this.courses = courses;
    }

    @Audited("create-section")
    @LogExecutionTime
    @Transactional
    public SectionResponse create(SectionRequest r) {
        Section s = new Section();
        fill(s, r);
        return toDto(sections.save(s));
    }

    @Audited("update-section")
    @Transactional
    public SectionResponse update(Long id, SectionRequest r) {
        Section s = sections.findLockedById(id).orElseThrow(() -> ApiException.notFound("Section not found"));
        fill(s, r);
        return toDto(sections.save(s));
    }

    @Audited("delete-section")
    @Transactional
    public void delete(Long id) {
        sections.findLockedById(id).orElseThrow(() -> ApiException.notFound("Section not found"));
        registration.retireSection(id);
        sections.deleteById(id);
    }

    public SectionResponse get(Long id) {
        return toDto(sections.findById(id).orElseThrow(() -> ApiException.notFound("Section " + id + " not found")));
    }

    public List<SectionResponse> list(Long termId, Long courseId) {
        List<Section> list = termId == null ? sections.findAll()
                : courseId == null ? sections.findByTermId(termId) : sections.findByTermIdAndCourseId(termId, courseId);
        return list.stream().map(this::toDto).toList();
    }

    private void fill(Section s, SectionRequest r) {
        if (!r.endTime().isAfter(r.startTime())) throw ApiException.badRequest("endTime must be after startTime");
        terms.findById(r.termId()).orElseThrow(() -> ApiException.notFound("Term " + r.termId() + " not found"));
        CourseClient.CourseView c;
        try {
            c = courses.getCourse(r.courseId());
        } catch (FeignException.NotFound e) {
            throw ApiException.notFound("Course " + r.courseId() + " not found");
        }
        if (!c.active()) throw ApiException.conflict("Course is deactivated");
        // Serialize overlap checks and writes for the destination term.
        terms.findLockedById(r.termId()).orElseThrow(() -> ApiException.notFound("Term " + r.termId() + " not found"));
        String hall = r.hall().strip();
        String instructor = r.instructor().strip();
        for (Section o : sections.findByTermId(r.termId())) {
            if (s.getId() != null && o.getId().equals(s.getId())) continue;
            if (o.getCourseId().equals(r.courseId()) && o.getGroupNumber() == r.groupNumber()) {
                throw ApiException.conflict("Group " + r.groupNumber() + " of this course already exists in the term");
            }
            boolean sameTime = o.getDayOfWeek() == r.dayOfWeek()
                    && o.getStartTime().isBefore(r.endTime()) && r.startTime().isBefore(o.getEndTime());
            if (sameTime && o.getHall().strip().equalsIgnoreCase(hall)) {
                throw ApiException.conflict("Hall " + r.hall() + " is already booked at that time by " + o.getCourseCode());
            }
            if (sameTime && o.getInstructor().strip().equalsIgnoreCase(instructor)) {
                throw ApiException.conflict("Instructor " + r.instructor() + " already teaches " + o.getCourseCode() + " at that time");
            }
        }
        s.setTermId(r.termId());
        s.setCourseId(r.courseId());
        s.setCourseCode(c.code());
        s.setCourseName(c.name());
        s.setCredits(c.credits());
        s.setGroupNumber(r.groupNumber());
        s.setDayOfWeek(r.dayOfWeek());
        s.setStartTime(r.startTime());
        s.setEndTime(r.endTime());
        s.setHall(hall);
        s.setInstructor(instructor);
        s.setCapacity(r.capacity());
    }

    private SectionResponse toDto(Section s) {
        return new SectionResponse(s.getId(), s.getTermId(), s.getCourseId(), s.getCourseCode(), s.getCourseName(), s.getCredits(),
                s.getGroupNumber(), s.getDayOfWeek(), s.getStartTime(), s.getEndTime(), s.getHall(), s.getInstructor(), s.getCapacity());
    }
}
