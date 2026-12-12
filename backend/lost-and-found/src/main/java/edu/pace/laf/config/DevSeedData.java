package edu.pace.laf.config;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;

import javax.sql.DataSource;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

/**
 * Seeds three login accounts (student, faculty, admin) and sample reports for local development, only when
 * the dev profile is on. Run with {@code --spring.profiles.active=dev}. All accounts use the password {@value #PASSWORD}.
 */
@Component
@Profile("dev")
public class DevSeedData implements CommandLineRunner {
    static final String PASSWORD = "Cod2-Twins-Moonwalk";
    static final String STUDENT_EMAIL = "student@pace.edu";
    static final String STAFF_EMAIL = "staff@pace.edu";
    static final String ADMIN_EMAIL = "admin@pace.edu";

    private final ReportRepository reports;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final DataSource dataSource;

    public DevSeedData(ReportRepository reports, UserRepository users, PasswordEncoder passwords, DataSource dataSource) {
        this.reports = reports;
        this.users = users;
        this.passwords = passwords;
        this.dataSource = dataSource;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Never seed a real database.
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.getMetaData().getURL().startsWith("jdbc:h2:mem:")) {
                throw new IllegalStateException("The dev seed data is only allowed in an in-memory H2 database.");
            }
        }
        if (users.existsByEmail(STUDENT_EMAIL)) return;

        User student = users.save(account("Sam Student", STUDENT_EMAIL, UserType.STUDENT));
        User staff = users.save(account("Stella Staff", STAFF_EMAIL, UserType.FACULTY));
        User admin = users.save(account("Alex Admin", ADMIN_EMAIL, UserType.ADMIN));

        LocalDate today = LocalDate.now();
        reports.saveAll(List.of(
            // Student's reports. The lost wallet and lost backpack pair with the staff's found items below.
            lost(student, "Black wallet", "Wallet", "Black", "Small black leather wallet, lost near the library entrance.", "NYC", "Library", today.minusDays(1)),
            lost(student, "Blue backpack", "Bag", "Blue", "Blue backpack with a front zipper and a small key ring.", "NYC", "Student Center", today.minusDays(2)),
            lost(student, "White headphones", "Electronics", "White", "Over-ear headphones in a white case.", "Westchester", "Classroom Building", today.minusDays(4)),
            found(student, "Green hoodie", "Clothing", "Green", "Green hooded sweatshirt left on the benches.", "Westchester", "Gym", today.minusDays(3),
                    "Dropped off at the gym front desk.", false),
            // Staff's reports.
            found(staff, "Black wallet", "Wallet", "Black", "Black leather wallet found by the library entrance.", "NYC", "Library", today,
                    "Pick up at the Security Office, Monday to Friday, 9am to 5pm.", true),
            found(staff, "Blue backpack", "Bag", "Blue", "Blue backpack with a key ring clipped to the front pocket.", "NYC", "Student Center", today.minusDays(1),
                    "Held at the Student Center information desk.", false),
            found(staff, "Silver keys", "Keys", "Gray", "Two keys on a plain metal ring.", "Westchester", "Cafeteria", today.minusDays(2),
                    "Ask for them at the cafeteria cashier.", true),
            lost(staff, "Black phone", "Phone", "Black", "Phone with a black protective case.", "NYC", "Gym", today.minusDays(5)),
            lost(staff, "Brown wallet", "Wallet", "Brown", "Folded brown wallet with a snap closure.", "NYC", "Library", today.minusDays(6)),
            // Closed reports, which should stay out of Browse.
            closed(student, "Returned umbrella", "Other", "Blue", "Closed example; not visible in Browse.", ReportSide.FOUND, ReportStatus.RESOLVED, today),
            closed(staff, "Withdrawn notebook", "Books", "Gray", "Closed example; not visible in Browse.", ReportSide.LOST, ReportStatus.WITHDRAWN, today),
            removed(student, admin, "Duplicate of another black wallet report.", today)
        ));
    }

    private User account(String name, String email, UserType type) {
        return User.builder().name(name).email(email).passwordHash(passwords.encode(PASSWORD)).userType(type).build();
    }

    private Report lost(User owner, String name, String category, String color, String description,
            String campus, String place, LocalDate date) {
        return Report.builder().owner(owner).side(ReportSide.LOST).status(ReportStatus.ACTIVE).itemName(name)
                .category(category).color(color).description(description).campus(campus).place(place).eventDate(date).build();
    }

    private Report found(User owner, String name, String category, String color, String description,
            String campus, String place, LocalDate date, String pickupInstructions, boolean shareEmail) {
        return Report.builder().owner(owner).side(ReportSide.FOUND).status(ReportStatus.ACTIVE).itemName(name)
                .category(category).color(color).description(description).campus(campus).place(place).eventDate(date)
                .pickupInstructions(pickupInstructions).shareEmail(shareEmail).build();
    }

    private Report closed(User owner, String name, String category, String color, String description,
            ReportSide side, ReportStatus status, LocalDate date) {
        return Report.builder().owner(owner).side(side).status(status).itemName(name).category(category).color(color)
                .description(description).campus("NYC").place("Library").eventDate(date).build();
    }

    private Report removed(User owner, User admin, String reason, LocalDate date) {
        Report report = closed(owner, "Duplicate wallet post", "Wallet", "Black", "Removed example; not visible in Browse.",
                ReportSide.LOST, ReportStatus.REMOVED, date);
        report.setRemovalReason(reason);
        report.setRemovedBy(admin);
        report.setRemovedAt(java.time.Instant.now());
        return report;
    }
}
