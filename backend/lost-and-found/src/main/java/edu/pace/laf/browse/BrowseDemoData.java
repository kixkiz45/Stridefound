package edu.pace.laf.browse;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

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

/** Add sample reports only when us4-demo is on. Users still need to log in. */
@Component
@Profile("us4-demo")
public class BrowseDemoData implements CommandLineRunner {
    private final ReportRepository reports;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final DataSource dataSource;

    public BrowseDemoData(ReportRepository reports, UserRepository users, PasswordEncoder passwords, DataSource dataSource) {
        this.reports = reports;
        this.users = users;
        this.passwords = passwords;
        this.dataSource = dataSource;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        // Stop if this is not an in-memory H2 database.
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.getMetaData().getURL().startsWith("jdbc:h2:mem:")) {
                throw new IllegalStateException("The us4-demo sample items are only allowed in an in-memory H2 database.");
            }
        }
        // Do not add another set if reports are already saved.
        if (reports.count() > 0) return;
        // This account only owns the sample reports.
        User owner = users.save(User.builder().name("Sample report owner")
                .email("us4-fixture-owner@example.invalid")
                .passwordHash(passwords.encode(UUID.randomUUID().toString()))
                .userType(UserType.FACULTY).build());
        LocalDate today = LocalDate.now();
        // Nine reports are active. The last three check that closed reports stay out of Browse.
        reports.saveAll(List.of(
            sample(owner, "Black wallet", "Wallet", "Black", "Small black leather wallet near the library entrance.", "NYC", "Library", ReportSide.FOUND, ReportStatus.ACTIVE, today),
            sample(owner, "Blue backpack", "Bag", "Blue", "Blue backpack with a front zipper and a small key ring.", "NYC", "Student Center", ReportSide.LOST, ReportStatus.ACTIVE, today.minusDays(1)),
            sample(owner, "Silver keys", "Keys", "Gray", "Two keys on a plain metal ring.", "Westchester", "Cafeteria", ReportSide.FOUND, ReportStatus.ACTIVE, today.minusDays(2)),
            sample(owner, "White headphones", "Electronics", "White", "Over-ear headphones in a white case.", "NYC", "Classroom Building", ReportSide.LOST, ReportStatus.ACTIVE, today.minusDays(3)),
            sample(owner, "Green hoodie", "Clothing", "Green", "Green hooded sweatshirt left near the benches.", "Westchester", "Gym", ReportSide.FOUND, ReportStatus.ACTIVE, today.minusDays(4)),
            sample(owner, "Brown wallet", "Wallet", "Brown", "Folded brown wallet with a snap closure.", "NYC", "Library", ReportSide.LOST, ReportStatus.ACTIVE, today.minusDays(5)),
            sample(owner, "Graph notebook", "Books", "Purple", "Purple notebook with graph paper.", "Westchester", "Library", ReportSide.FOUND, ReportStatus.ACTIVE, today.minusDays(6)),
            sample(owner, "Black phone", "Phone", "Black", "Phone with a black protective case.", "NYC", "Gym", ReportSide.LOST, ReportStatus.ACTIVE, today.minusDays(7)),
            sample(owner, "Red tote bag", "Bag", "Red", "Plain red canvas tote bag.", "Westchester", "Student Center", ReportSide.FOUND, ReportStatus.ACTIVE, today.minusDays(8)),
            sample(owner, "Returned umbrella", "Other", "Blue", "Closed example; not visible in Browse.", "NYC", "Library", ReportSide.FOUND, ReportStatus.RESOLVED, today),
            sample(owner, "Withdrawn notebook", "Books", "Gray", "Closed example; not visible in Browse.", "NYC", "Library", ReportSide.LOST, ReportStatus.WITHDRAWN, today),
            sample(owner, "Removed duplicate", "Other", "Black", "Closed example; not visible in Browse.", "NYC", "Library", ReportSide.LOST, ReportStatus.REMOVED, today)
        ));
    }

    private Report sample(User owner, String name, String category, String color, String description,
            String campus, String place, ReportSide side, ReportStatus status, LocalDate date) {
        return Report.builder().owner(owner).itemName(name).category(category).color(color).description(description)
                .campus(campus).place(place).side(side).status(status).eventDate(date).build();
    }
}
