package com.uni.grade.service;

import com.uni.grade.client.CourseClient;
import com.uni.grade.client.CourseClient.CurriculumItem;
import com.uni.grade.client.UserClient;
import com.uni.grade.dto.Dtos.*;
import com.uni.grade.model.GradeRecord;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProgressService {
    private final GradeService grades;
    private final CourseClient courses;

    public ProgressService(GradeService grades, CourseClient courses) {
        this.grades = grades;
        this.courses = courses;
    }

    public DegreeProgress progress(Long studentId) {
        UserClient.AcademicInfo info = grades.info(studentId);
        List<CurriculumItem> curriculum = courses.curriculum(info.majorId());
        List<GradeRecord> counted = grades.countedFor(studentId);
        Set<Long> passed = counted.stream().filter(GradeRecord::isPassed).map(GradeRecord::getCourseId).collect(Collectors.toSet());
        Set<Long> failed = counted.stream().filter(g -> !g.isPassed()).map(GradeRecord::getCourseId).collect(Collectors.toSet());

        List<ItemProgress> items = new ArrayList<>();
        for (CurriculumItem i : curriculum) {
            String status = passed.contains(i.courseId()) ? "PASSED" : failed.contains(i.courseId()) ? "FAILED" : "NOT_TAKEN";
            items.add(new ItemProgress(i.courseId(), i.courseCode(), i.courseName(), i.credits(), i.level(), canonicalCategory(i.category()),
                    i.compulsory(), status));
        }
        List<LevelProgress> levels = new ArrayList<>();
        for (int l = 1; l <= 4; l++) {
            final int lv = l;
            int req = items.stream().filter(x -> x.level() == lv && x.compulsory()).mapToInt(ItemProgress::credits).sum();
            int earned = items.stream().filter(x -> x.level() == lv && "PASSED".equals(x.status())).mapToInt(ItemProgress::credits).sum();
            levels.add(new LevelProgress(l, req, earned));
        }
        List<CategoryProgress> cats = new ArrayList<>();
        for (String c : List.of("UNIVERSITY", "FACULTY", "MAJOR", "ELECTIVE")) {
            int req = items.stream().filter(x -> x.category().equals(c) && x.compulsory()).mapToInt(ItemProgress::credits).sum();
            int earned = items.stream().filter(x -> x.category().equals(c) && "PASSED".equals(x.status())).mapToInt(ItemProgress::credits).sum();
            cats.add(new CategoryProgress(c, req, earned));
        }
        int required = items.stream().filter(ItemProgress::compulsory).mapToInt(ItemProgress::credits).sum();
        int earnedRequired = items.stream().filter(x -> x.compulsory() && "PASSED".equals(x.status())).mapToInt(ItemProgress::credits).sum();
        double percent = required == 0 ? 0 : Math.round(Math.min(100.0, earnedRequired * 100.0 / required) * 10) / 10.0;
        return new DegreeProgress(studentId, info.majorId(), info.earnedHours(), required, percent, levels, cats, items);
    }

    private String canonicalCategory(String category) {
        return "COLLEGE".equals(category) ? "FACULTY" : category;
    }

    public GraduationCheck graduation(Long studentId) {
        UserClient.AcademicInfo info = grades.info(studentId);
        DegreeProgress p = progress(studentId);
        List<String> missing = new ArrayList<>();
        if (info.majorId() == null) missing.add("No major chosen yet");
        p.items().stream().filter(x -> x.compulsory() && !"PASSED".equals(x.status()))
                .forEach(x -> missing.add("Compulsory course not passed: " + x.courseCode()));
        if (info.gpa() < 2.0) missing.add("Cumulative GPA " + info.gpa() + " is below 2.0");
        return new GraduationCheck(studentId, missing.isEmpty(), info.gpa(), missing);
    }
}
