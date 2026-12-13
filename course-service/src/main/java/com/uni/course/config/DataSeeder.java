package com.uni.course.config;

import com.uni.course.model.StudySystem;
import com.uni.course.repository.StudySystemRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataSeeder implements CommandLineRunner {
    private final StudySystemRepository repo;

    public DataSeeder(StudySystemRepository repo) { this.repo = repo; }

    @Override
    public void run(String... args) {
        seed("MAINSTREAM", 3);
        seed("CREDIT", 1);
    }

    private void seed(String code, int level) {
        if (repo.findByCode(code).isPresent()) return;
        StudySystem s = new StudySystem();
        s.setCode(code);
        s.setSpecializationLevel(level);
        repo.save(s);
    }
}
