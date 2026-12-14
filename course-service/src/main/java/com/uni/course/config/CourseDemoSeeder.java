package com.uni.course.config;

import com.uni.course.model.Category;
import com.uni.course.model.Course;
import com.uni.course.model.CurriculumItem;
import com.uni.course.model.Major;
import com.uni.course.model.Prerequisite;
import com.uni.course.repository.CourseRepository;
import com.uni.course.repository.CurriculumItemRepository;
import com.uni.course.repository.MajorRepository;
import com.uni.course.repository.PrerequisiteRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;


@Component
@Order(2)
@ConditionalOnProperty(name = "demo.seed", havingValue = "true", matchIfMissing = true)
public class CourseDemoSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(CourseDemoSeeder.class);

    private final MajorRepository majors;
    private final CourseRepository courses;
    private final PrerequisiteRepository prerequisites;
    private final CurriculumItemRepository curriculum;

    public CourseDemoSeeder(MajorRepository majors, CourseRepository courses,
                          PrerequisiteRepository prerequisites, CurriculumItemRepository curriculum) {
        this.majors = majors;
        this.courses = courses;
        this.prerequisites = prerequisites;
        this.curriculum = curriculum;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Major cs = major("CS", "Computer Science");
        Major is = major("IS", "Information Systems");
        Major ai = major("AI", "Artificial Intelligence");
        major("IT", "Information Technology");
        major("SWE", "Software Engineering");
        major("ME", "Medical Engineering");

        Course cs101 = course("CS101", "Programming Fundamentals", 3);
        Course ma101 = course("MA101", "Calculus I", 3);
        Course uni100 = course("UNI100", "Academic Writing", 2);
        Course cs102 = course("CS102", "Data Structures", 3);
        Course is201 = course("IS201", "Database Systems", 3);
        Course cs201 = course("CS201", "Operating Systems", 3);
        Course ai301 = course("AI301", "Machine Learning", 3);

        prerequisite(cs102, cs101);
        prerequisite(cs201, cs102);
        prerequisite(ai301, cs102);

        item(uni100, 1, Category.UNIVERSITY, true, null);
        item(ma101, 1, Category.FACULTY, true, null);
        item(cs101, 1, Category.FACULTY, true, null);
        item(cs102, 2, Category.FACULTY, true, null);
        item(is201, 2, Category.MAJOR, true, is);
        item(cs201, 2, Category.MAJOR, true, cs);
        item(ai301, 3, Category.MAJOR, true, ai);

        log.info("Demo catalog ready: {} majors, {} courses, {} curriculum items",
                majors.count(), courses.count(), curriculum.count());
    }

    private Major major(String code, String name) {
        return majors.findAll().stream().filter(m -> code.equalsIgnoreCase(m.getCode().strip())).findFirst().orElseGet(() -> {
            Major m = new Major();
            m.setCode(code);
            m.setName(name);
            m.setActive(true);
            log.info("Seeding major {}", code);
            return majors.save(m);
        });
    }

    private Course course(String code, String name, int credits) {
        return courses.findAll().stream().filter(c -> code.equals(c.getCode())).findFirst().orElseGet(() -> {
            Course c = new Course();
            c.setCode(code);
            c.setName(name);
            c.setCredits(credits);
            c.setActive(true);
            log.info("Seeding course {}", code);
            return courses.save(c);
        });
    }

    private void prerequisite(Course course, Course prerequisite) {
        boolean exists = prerequisites.findByCourseId(course.getId()).stream()
                .anyMatch(p -> prerequisite.getId().equals(p.getPrerequisiteId()));
        if (exists) return;
        Prerequisite p = new Prerequisite();
        p.setCourseId(course.getId());
        p.setPrerequisiteId(prerequisite.getId());
        prerequisites.save(p);
    }

    private void item(Course course, int level, Category category, boolean compulsory, Major major) {
        if (!curriculum.findByCourseId(course.getId()).isEmpty()) return;
        CurriculumItem i = new CurriculumItem();
        i.setCourseId(course.getId());
        i.setLevel(level);
        i.setCategory(category);
        i.setCompulsory(compulsory);
        i.setMajorId(major == null ? null : major.getId());
        curriculum.save(i);
    }

    public static Map<String, Integer> demoCoursePlan() {
        Map<String, Integer> plan = new LinkedHashMap<>();
        plan.put("CS101", 1);
        plan.put("MA101", 1);
        plan.put("UNI100", 1);
        plan.put("CS102", 2);
        plan.put("IS201", 2);
        plan.put("CS201", 2);
        plan.put("AI301", 3);
        return plan;
    }
}
