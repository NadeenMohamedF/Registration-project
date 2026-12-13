package com.uni.user.config;

import com.uni.user.model.Role;
import com.uni.user.model.User;
import com.uni.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.existsByEmailIgnoreCase("admin@uni.edu")) return;
        User a = new User();
        a.setName("System Admin");
        a.setEmail("admin@uni.edu");
        a.setPasswordHash(encoder.encode("Admin@123"));
        a.setRole(Role.ADMIN);
        users.save(a);
        log.info("Seeded default admin admin@uni.edu");
    }
}
