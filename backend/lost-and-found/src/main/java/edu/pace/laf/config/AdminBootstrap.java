package edu.pace.laf.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.entities.UserType;
import edu.pace.laf.repositories.UserRepository;

/**
 * Promotes the already-registered user whose email is {@code app.admin.email} to ADMIN at startup.
 * Admin access is assigned here, never through registration. Does nothing if the property is blank
 * or no user has that email.
 */
@Component
@Order(0)
public class AdminBootstrap implements CommandLineRunner {
    private final UserRepository users;
    private final String adminEmail;

    public AdminBootstrap(UserRepository users, @Value("${app.admin.email:}") String adminEmail) {
        this.users = users;
        this.adminEmail = adminEmail;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (adminEmail == null || adminEmail.isBlank()) return;
        users.findByEmail(adminEmail.trim()).ifPresent(user -> {
            if (user.getUserType() != UserType.ADMIN) {
                user.setUserType(UserType.ADMIN);
                users.save(user);
            }
        });
    }
}
