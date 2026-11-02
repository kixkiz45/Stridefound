package edu.pace.laf.matching;

import java.sql.Connection;
import java.time.LocalDate;

import javax.sql.DataSource;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

/**
 * Fictional wallet-story data for demos, manual testing and manual screenshots.
 *
 * <p>Runs ONLY when the backend is started with the {@code us5-demo} profile (named like Browse's
 * {@code us4-demo}), and only on the in-memory H2 database:</p>
 * <pre>
 *   cd backend/lost-and-found
 *   ./mvnw spring-boot:run -Dspring-boot.run.profiles=us5-demo
 * </pre>
 * <p>The H2 database is emptied on every restart, so the data is created again each time.
 * Sign in as {@code demo.student@pace.edu} / {@code demo-password}, open My Reports and click
 * "View possible matches" on the Black wallet: 86, 64 and 30 (the same as the tests).
 * The Laptop charger shows "No matches yet".</p>
 *
 * <p>Found reports can also be posted on the site (Report Item, Story 3). This data just gives
 * every tester the same starting point, with known scores.</p>
 */
@Component
@Profile("us5-demo")
public class MatchingDemoData implements CommandLineRunner {

    static final String PASSWORD = "demo-password";
    private static final LocalDate SEP_10 = LocalDate.of(2026, 9, 10);

    private final UserRepository users;
    private final ReportRepository reports;
    private final PasswordEncoder passwordEncoder;
    private final DataSource dataSource;

    public MatchingDemoData(UserRepository users, ReportRepository reports, PasswordEncoder passwordEncoder,
            DataSource dataSource) {
        this.users = users;
        this.reports = reports;
        this.passwordEncoder = passwordEncoder;
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) throws Exception {
        // Same safety rule as Browse's demo: never add sample data to a real, saved database.
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.getMetaData().getURL().startsWith("jdbc:h2:mem:")) {
                throw new IllegalStateException("The us5-demo sample data is only allowed in an in-memory H2 database.");
            }
        }
        if (users.existsByEmail("demo.student@pace.edu")) {
            return; // already loaded
        }
        User student = account("Demo Student", "demo.student@pace.edu", UserType.STUDENT);
        User faculty = account("Demo Faculty", "demo.faculty@pace.edu", UserType.FACULTY);
        User finder = account("Demo Finder", "demo.finder@pace.edu", UserType.STUDENT);

        // Saved one at a time, in this order, so the ids are predictable on a fresh start.
        report(student, ReportSide.LOST, ReportStatus.ACTIVE, "Black wallet", "Wallet", "Black",
                "Small black leather wallet with a zip pocket.", SEP_10, "NYC", "Library");
        report(faculty, ReportSide.FOUND, ReportStatus.ACTIVE, "Black wallet", "Wallet", "Black",
                "Black leather wallet found on a library table.", SEP_10.plusDays(1), "NYC", "Library");
        report(finder, ReportSide.FOUND, ReportStatus.ACTIVE, "Wallet", "Wallet", "Black",
                "Wallet with a few receipts inside.", SEP_10.plusDays(2), "NYC", "Student Center");
        report(faculty, ReportSide.FOUND, ReportStatus.ACTIVE, "Water bottle", "Other", "Blue",
                "Metal water bottle with stickers.", SEP_10, "NYC", "Library");
        report(finder, ReportSide.FOUND, ReportStatus.RESOLVED, "Black wallet", "Wallet", "Black",
                "Small black leather wallet.", SEP_10, "NYC", "Library");
        report(student, ReportSide.LOST, ReportStatus.ACTIVE, "Laptop charger", "Electronics", "White",
                "White laptop charger with a long cable.", LocalDate.of(2026, 8, 1), "Westchester",
                "Classroom Building");
    }

    private User account(String name, String email, UserType type) {
        return users.save(User.builder()
                .name(name)
                .email(email)
                .passwordHash(passwordEncoder.encode(PASSWORD))
                .userType(type)
                .build());
    }

    private void report(User owner, ReportSide side, ReportStatus status, String itemName, String category,
            String color, String description, LocalDate date, String campus, String place) {
        reports.save(Report.builder()
                .owner(owner)
                .side(side)
                .status(status)
                .itemName(itemName)
                .category(category)
                .color(color)
                .description(description)
                .eventDate(date)
                .campus(campus)
                .place(place)
                .build());
    }
}
