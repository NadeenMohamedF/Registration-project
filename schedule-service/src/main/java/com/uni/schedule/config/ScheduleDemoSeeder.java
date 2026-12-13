package com.uni.schedule.config;

import com.uni.schedule.client.CourseClient;
import com.uni.schedule.model.RegistrationWindow;
import com.uni.schedule.common.ApiException;
import com.uni.schedule.dto.Dtos.SectionRequest;
import com.uni.schedule.model.Term;
import com.uni.schedule.model.TermStatus;
import com.uni.schedule.repository.RegistrationWindowRepository;
import com.uni.schedule.repository.SectionRepository;
import com.uni.schedule.repository.TermRepository;
import com.uni.schedule.service.SectionService;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;


@Component
@ConditionalOnProperty(name = "demo.seed", havingValue = "true", matchIfMissing = true)
public class ScheduleDemoSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(ScheduleDemoSeeder.class);
    private static final String TERM_NAME = "Spring 2027";

    private final TermRepository terms;
    private final RegistrationWindowRepository windows;
    private final SectionRepository sections;
    private final CourseClient courses;
    private final SectionService sectionService;

    public ScheduleDemoSeeder(TermRepository terms, RegistrationWindowRepository windows,
                          SectionRepository sections, CourseClient courses, SectionService sectionService) {
        this.terms = terms;
        this.windows = windows;
        this.sections = sections;
        this.courses = courses;
        this.sectionService = sectionService;
    }

    @Override
    public void run(String... args) {
        Long termId = seedTerm();
        seedWindows(termId);
        Thread t = new Thread(() -> seedSections(termId), "demo-section-seeder");
        t.setDaemon(true);
        t.start();
    }

    private Long seedTerm() {
        Term term = terms.findAll().stream().filter(x -> TERM_NAME.equals(x.getName())).findFirst().orElseGet(() -> {
            Term t = new Term();
            t.setName(TERM_NAME);
            t.setStatus(TermStatus.REGISTRATION);
            t.setStartDate(LocalDate.of(2027, 2, 1));
            t.setEndDate(LocalDate.of(2027, 6, 1));
            t.setRegistrationDeadline(LocalDateTime.of(2027, 2, 28, 23, 59));
            t.setDropDeadline(LocalDateTime.of(2027, 3, 15, 23, 59));
            t.setGroupChangeDeadline(LocalDateTime.of(2027, 3, 1, 23, 59));
            log.info("Seeding term {} (status REGISTRATION)", TERM_NAME);
            return terms.save(t);
        });
        return term.getId();
    }

    private void seedWindows(Long termId) {
        for (int level = 1; level <= 4; level++) {
            if (windows.existsByTermIdAndLevel(termId, level)) continue;
            RegistrationWindow w = new RegistrationWindow();
            w.setTermId(termId);
            w.setLevel(level);
            w.setOpensAt(LocalDateTime.now().minusDays(1));
            w.setClosesAt(LocalDateTime.of(2027, 2, 28, 23, 59));
            windows.save(w);
        }
    }

    private void seedSections(Long termId) {
        DayOfWeek[] days = {DayOfWeek.SATURDAY, DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY};
        LocalTime[] starts = {LocalTime.of(9, 0), LocalTime.of(11, 0), LocalTime.of(13, 0)};
        String[] halls = {"Hall A", "Hall B", "Hall C"};
        for (int attempt = 1; attempt <= 40; attempt++) {
            try {
                List<CourseClient.CourseView> all = courses.all();
                if (all == null || all.isEmpty()) throw new IllegalStateException("course-service has no courses yet");
                int made = 0;
                int i = 0;
                for (CourseClient.CourseView c : all) {
                    if (!sections.findByTermIdAndCourseId(termId, c.id()).isEmpty()) { i++; continue; }
                    LocalTime start = starts[i % starts.length];
                    SectionRequest request = new SectionRequest(termId, c.id(), 1, days[i % days.length],
                            start, start.plusMinutes(90), halls[i % halls.length],
                            "Dr. " + c.code().charAt(0) + " Instructor", 30);
                    try {
                        sectionService.create(request);
                        made++;
                    } catch (ApiException e) {
                        if (e.getStatus() != HttpStatus.CONFLICT) throw e;
                        log.info("Skipping demo section {}: {}", c.code(), e.getMessage());
                    }
                    i++;
                }
                log.info("Demo sections ready for term {}: {} created, {} total", TERM_NAME, made, sections.count());
                return;
            } catch (Exception e) {
                log.info("Waiting for course-service to seed demo sections (attempt {}): {}", attempt, e.getMessage());
                try { Thread.sleep(3000); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
            }
        }
        log.warn("Demo sections were not created: course-service did not answer in time");
    }
}
