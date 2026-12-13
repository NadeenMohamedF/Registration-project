package com.uni.course.service;

import com.uni.course.aop.Audited;
import com.uni.course.common.ApiException;
import com.uni.course.dto.Dtos.*;
import com.uni.course.model.*;
import com.uni.course.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class CurriculumService {
    private final CurriculumItemRepository items;
    private final CourseRepository courses;
    private final MajorRepository majors;

    public CurriculumService(CurriculumItemRepository items, CourseRepository courses, MajorRepository majors) {
        this.items = items;
        this.courses = courses;
        this.majors = majors;
    }

    @Audited("add-curriculum-item")
    @Transactional
    public CurriculumItemResponse addItem(CurriculumItemRequest r) {
        Course c = courses.findById(r.courseId()).orElseThrow(() -> ApiException.notFound("Course not found"));
        if (!c.isActive()) throw ApiException.conflict("Course is deactivated");
        Category category = r.category();
        Long majorId = r.majorId();
        if (category == Category.ELECTIVE && r.compulsory()) {
            throw ApiException.badRequest("Elective items cannot be compulsory");
        }
        if (category == Category.MAJOR && majorId == null) {
            throw ApiException.badRequest("MAJOR category items need a majorId");
        }
        if ((category == Category.UNIVERSITY || category == Category.FACULTY) && majorId != null) {
            throw ApiException.badRequest("UNIVERSITY and FACULTY items are shared and must not have a majorId");
        }
        if (majorId != null) {
            Major m = majors.findById(majorId).orElseThrow(() -> ApiException.notFound("Major not found"));
            if (!m.isActive()) throw ApiException.conflict("Major is deactivated");
        }
        boolean duplicate = items.findByCourseId(r.courseId()).stream().anyMatch(i -> Objects.equals(i.getMajorId(), majorId));
        if (duplicate) throw ApiException.conflict("Course is already in this curriculum");
        CurriculumItem i = new CurriculumItem();
        i.setCourseId(r.courseId());
        i.setLevel(r.level());
        i.setCategory(category);
        i.setCompulsory(r.compulsory());
        i.setMajorId(majorId);
        return toDto(items.save(i), c);
    }

    @Audited("remove-curriculum-item")
    @Transactional
    public void removeItem(Long id) {
        if (!items.existsById(id)) throw ApiException.notFound("Curriculum item not found");
        items.deleteById(id);
    }

    /** The curriculum of a student: shared items plus the items of their major (if they have one). */
    public List<CurriculumItemResponse> curriculum(Long majorId, boolean allMajors) {
        List<CurriculumItem> list = new ArrayList<>(items.findByMajorIdIsNull());
        if (allMajors) list = new ArrayList<>(items.findAll());
        else if (majorId != null) list.addAll(items.findByMajorId(majorId));
        Map<Long, Course> byId = new HashMap<>();
        courses.findAllById(list.stream().map(CurriculumItem::getCourseId).toList()).forEach(c -> byId.put(c.getId(), c));
        return list.stream()
                .filter(i -> byId.containsKey(i.getCourseId()))
                .sorted(Comparator.comparingInt(CurriculumItem::getLevel).thenComparing(CurriculumItem::getId))
                .map(i -> toDto(i, byId.get(i.getCourseId()))).toList();
    }

    public CurriculumCheck check(Long courseId, Long majorId) {
        List<CurriculumItem> all = items.findByCourseId(courseId);
        boolean majorSpecificSomewhere = all.stream().anyMatch(i -> i.getMajorId() != null);
        Optional<CurriculumItem> mine = all.stream()
                .filter(i -> i.getMajorId() == null || Objects.equals(i.getMajorId(), majorId)).findFirst();
        boolean requiresMajor = mine.isEmpty() && majorSpecificSomewhere && majorId == null;
        return new CurriculumCheck(courseId, mine.isPresent(), requiresMajor, mine.map(CurriculumItem::getLevel).orElse(null));
    }

    private CurriculumItemResponse toDto(CurriculumItem i, Course c) {
        return new CurriculumItemResponse(i.getId(), c.getId(), c.getCode(), c.getName(), c.getCredits(),
                i.getLevel(), i.getCategory(), i.isCompulsory(), i.getMajorId());
    }
}
