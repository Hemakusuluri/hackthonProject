package com.starlightstays.user.config;

import com.starlightstays.user.entity.Role;
import com.starlightstays.user.entity.User;
import com.starlightstays.user.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByEmail("admin@starlight.com")) {
            User admin = new User();
            admin.setFullName("Starlight System Administrator");
            admin.setEmail("admin@starlight.com");
            admin.setPhone("+1-800-555-0199");
            admin.setPasswordHash(passwordEncoder.encode("Admin@123456"));
            admin.setRole(Role.ADMIN);
            admin.setEnabled(true);
            admin.setCreatedAt(LocalDateTime.now());
            userRepository.save(admin);
            log.info("Default ADMIN user seeded: admin@starlight.com");
        }

        if (!userRepository.existsByEmail("john@example.com")) {
            User user = new User();
            user.setFullName("John Doe");
            user.setEmail("john@example.com");
            user.setPhone("+1-555-010-2345");
            user.setPasswordHash(passwordEncoder.encode("User@123456"));
            user.setRole(Role.USER);
            user.setEnabled(true);
            user.setCreatedAt(LocalDateTime.now());
            userRepository.save(user);
            log.info("Default USER seeded: john@example.com");
        }

        if (!userRepository.existsByEmail("manager.mumbai@starlight.com")) {
            User manager = new User();
            manager.setFullName("Mumbai Property Manager");
            manager.setEmail("manager.mumbai@starlight.com");
            manager.setPhone("+91-22-555-8899");
            manager.setPasswordHash(passwordEncoder.encode("Manager@123456"));
            manager.setRole(Role.PROPERTY_MANAGER);
            manager.setPropertyId(1L);
            manager.setEnabled(true);
            manager.setCreatedAt(LocalDateTime.now());
            userRepository.save(manager);
            log.info("Default PROPERTY_MANAGER seeded: manager.mumbai@starlight.com for Property 1");
        }
    }
}
