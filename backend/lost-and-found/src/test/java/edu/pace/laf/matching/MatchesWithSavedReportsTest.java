package edu.pace.laf.matching;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

/**
 * The whole Story 5 path with saved reports: HTTP request -> login rules -> MatchController
 * -> MatchService -> ReportMatchCandidateSource -> ReportRepository -> H2 database.
 *
 * <p>Saves the Project Plan wallet story (fictional) and expects the same scores as the
 * unit tests: 86, 64 and 30. {@code @Transactional} undoes every save after each test.</p>
 *
 * <p>The minimum score is pinned to the Project Plan default (30) so this test checks the
 * connection to saved reports, and keeps passing if the team tunes the cutoff in
 * application.properties.</p>
 */
@SpringBootTest(properties = "app.matching.minimum-score=30")
@AutoConfigureMockMvc
@Transactional
class MatchesWithSavedReportsTest {

    private static final String STUDENT = "wallet-story-student@pace.edu";
    private static final String FACULTY = "wallet-story-faculty@pace.edu";
    private static final String OTHER = "wallet-story-other@pace.edu";
    private static final String ANOTHER = "wallet-story-another@pace.edu";
    private static final LocalDate SEP_10 = LocalDate.of(2026, 9, 10);

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private ReportRepository reports;

    private Report lostWallet;
    private Report foundWalletLibrary;
    private Report foundWalletStudentCenter;
    private Report foundWaterBottle;
    private Report foundWalletResolved;
    private Report foundWalletByStudent;

    @BeforeEach
    void saveTheWalletStory() {
        User student = account("Test Student", STUDENT, UserType.STUDENT);
        User faculty = account("Test Faculty", FACULTY, UserType.FACULTY);
        User other = account("Test Other", OTHER, UserType.STUDENT);
        User another = account("Test Another", ANOTHER, UserType.FACULTY);

        lostWallet = save(student, ReportSide.LOST, ReportStatus.ACTIVE, "Black wallet", "Wallet", "Black",
                "Small black leather wallet with a zip pocket.", SEP_10, "NYC", "Library");
        foundWalletLibrary = save(faculty, ReportSide.FOUND, ReportStatus.ACTIVE, "Black wallet", "Wallet", "Black",
                "Black leather wallet found on a library table.", SEP_10.plusDays(1), "NYC", "Library");
        foundWalletStudentCenter = save(other, ReportSide.FOUND, ReportStatus.ACTIVE, "Wallet", "Wallet", "Black",
                "Wallet with a few receipts inside.", SEP_10.plusDays(2), "NYC", "Student Center");
        foundWaterBottle = save(another, ReportSide.FOUND, ReportStatus.ACTIVE, "Water bottle", "Bottle", "Blue",
                "Metal water bottle with stickers.", SEP_10, "NYC", "Library");
        foundWalletResolved = save(other, ReportSide.FOUND, ReportStatus.RESOLVED, "Black wallet", "Wallet", "Black",
                "Small black leather wallet.", SEP_10, "NYC", "Library");
        foundWalletByStudent = save(student, ReportSide.FOUND, ReportStatus.ACTIVE, "Black wallet", "Wallet", "Black",
                "Small black leather wallet.", SEP_10, "NYC", "Library");
    }

    @Test
    void ownerSeesRankedMatchesFromSavedReports() throws Exception {
        mvc.perform(get(url(lostWallet)).with(user(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportId").value(lostWallet.getId()))
                .andExpect(jsonPath("$.type").value("LOST"))
                .andExpect(jsonPath("$.matches.length()").value(3))
                .andExpect(jsonPath("$.matches[0].reportId").value(foundWalletLibrary.getId()))
                .andExpect(jsonPath("$.matches[0].score").value(86))
                .andExpect(jsonPath("$.matches[1].reportId").value(foundWalletStudentCenter.getId()))
                .andExpect(jsonPath("$.matches[1].score").value(64))
                .andExpect(jsonPath("$.matches[2].reportId").value(foundWaterBottle.getId()))
                .andExpect(jsonPath("$.matches[2].score").value(30));
    }

    @Test
    void ownAndClosedReportsAreNeverSuggested() throws Exception {
        mvc.perform(get(url(lostWallet)).with(user(STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matches[?(@.reportId == " + foundWalletByStudent.getId() + ")]").isEmpty())
                .andExpect(jsonPath("$.matches[?(@.reportId == " + foundWalletResolved.getId() + ")]").isEmpty());
    }

    @Test
    void finderSeesTheLostWalletFromTheOtherSide() throws Exception {
        mvc.perform(get(url(foundWalletLibrary)).with(user(FACULTY)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("FOUND"))
                .andExpect(jsonPath("$.matches[0].reportId").value(lostWallet.getId()))
                .andExpect(jsonPath("$.matches[0].score").value(86));
    }

    @Test
    void someoneElsesReportIsForbidden() throws Exception {
        mvc.perform(get(url(lostWallet)).with(user(FACULTY)))
                .andExpect(status().isForbidden());
    }

    @Test
    void closedReportIsAConflict() throws Exception {
        mvc.perform(get(url(foundWalletResolved)).with(user(OTHER)))
                .andExpect(status().isConflict());
    }

    private static String url(Report report) {
        return "/api/reports/" + report.getId() + "/matches";
    }

    private User account(String name, String email, UserType type) {
        return users.save(User.builder()
                .name(name)
                .email(email)
                .passwordHash("not-used-in-this-test")
                .userType(type)
                .build());
    }

    private Report save(User owner, ReportSide side, ReportStatus status, String itemName, String category,
            String color, String description, LocalDate date, String campus, String place) {
        return reports.save(Report.builder()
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
