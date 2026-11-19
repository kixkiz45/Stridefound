package edu.pace.laf.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

// Full stack: real security filters, controllers, services and an isolated H2 database.
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:us8_endpoint_tests;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
@Transactional
class AdminReportEndpointTest {
    private static final String ADMIN = "us8-admin@pace.edu";
    private static final String OWNER = "us8-owner@pace.edu";
    private static final String OTHER = "us8-other@pace.edu";

    @Autowired private MockMvc mvc;
    @Autowired private ReportRepository reports;
    @Autowired private UserRepository users;
    private Report lost;
    private Report found;

    @BeforeEach
    void seed() {
        users.saveAndFlush(User.builder().name("Test Admin").email(ADMIN).passwordHash("hash-a").userType(UserType.ADMIN).build());
        User owner = users.saveAndFlush(User.builder().name("Test Owner").email(OWNER).passwordHash("hash-o")
                .userType(UserType.STUDENT).build());
        User other = users.saveAndFlush(User.builder().name("Test Other").email(OTHER).passwordHash("hash-x")
                .userType(UserType.FACULTY).build());
        lost = reports.saveAndFlush(report(owner, ReportSide.LOST));
        found = reports.saveAndFlush(report(other, ReportSide.FOUND));
    }

    private Report report(User owner, ReportSide side) {
        return Report.builder().owner(owner).side(side).itemName("Black wallet").category("Wallet").color("Black")
                .description("Small black leather wallet").eventDate(LocalDate.now().minusDays(1)).campus("NYC")
                .place("Library").pickupInstructions(side == ReportSide.FOUND ? "Security office" : null).build();
    }

    private void remove(Report report, String reason) throws Exception {
        mvc.perform(post("/api/admin/reports/" + report.getId() + "/remove").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + reason + "\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void ordinaryUserCannotUseAdminEndpoints() throws Exception {
        mvc.perform(get("/api/admin/reports").with(user(OWNER).roles("STUDENT"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/reports/" + lost.getId() + "/remove").with(user(OWNER).roles("STUDENT")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Fake\"}"))
                .andExpect(status().isForbidden());
        assertThat(reports.findById(lost.getId()).orElseThrow().getStatus()).isEqualTo(ReportStatus.ACTIVE);
    }

    @Test
    void adminListsAllStatusesAndFiltersThem() throws Exception {
        found.setStatus(ReportStatus.RESOLVED);
        reports.saveAndFlush(found);
        mvc.perform(get("/api/admin/reports").with(user(ADMIN).roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/admin/reports?status=RESOLVED").with(user(ADMIN).roles("ADMIN")))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(found.getId()));
        mvc.perform(get("/api/admin/reports?side=LOST&status=ACTIVE").with(user(ADMIN).roles("ADMIN")))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(lost.getId()));
    }

    @Test
    void removalIsSavedWithAdminAndTime() throws Exception {
        remove(lost, "Fake report");
        Report saved = reports.findById(lost.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.REMOVED);
        assertThat(saved.getRemovalReason()).isEqualTo("Fake report");
        assertThat(saved.getRemovedBy().getEmail()).isEqualTo(ADMIN);
        assertThat(saved.getRemovedAt()).isNotNull();
    }

    @Test
    void removingTwiceOrAClosedReportGives409() throws Exception {
        remove(lost, "Duplicate");
        mvc.perform(post("/api/admin/reports/" + lost.getId() + "/remove").with(user(ADMIN).roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Again\"}"))
                .andExpect(status().isConflict());
        assertThat(reports.findById(lost.getId()).orElseThrow().getRemovalReason()).isEqualTo("Duplicate");
    }

    @Test
    void removedReportDisappearsFromBrowseAndMatching() throws Exception {
        mvc.perform(get("/api/reports").with(user(OWNER).roles("STUDENT"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2));
        mvc.perform(get("/api/reports/" + lost.getId() + "/matches").with(user(OWNER).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.matches.length()").value(1));

        remove(found, "Fake report");

        mvc.perform(get("/api/reports").with(user(OWNER).roles("STUDENT")))
                .andExpect(jsonPath("$.items.length()").value(1));
        mvc.perform(get("/api/reports/" + found.getId()).with(user(OWNER).roles("STUDENT")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/reports/" + lost.getId() + "/matches").with(user(OWNER).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.matches.length()").value(0));
        // The removed report's own owner can no longer ask for its matches or resolve it.
        mvc.perform(get("/api/reports/" + found.getId() + "/matches").with(user(OTHER).roles("FACULTY")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/reports/" + found.getId() + "/resolve").with(user(OTHER).roles("FACULTY")).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void authorSeesReasonButNotWhichAdminAndOthersCannotOpenIt() throws Exception {
        remove(lost, "Fake report");
        String mine = mvc.perform(get("/api/reports/mine").with(user(OWNER).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("REMOVED"))
                .andExpect(jsonPath("$[0].removalReason").value("Fake report"))
                .andExpect(jsonPath("$[0].removedAt").exists())
                .andExpect(jsonPath("$[0].removedBy").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(mine).doesNotContain("Test Admin", ADMIN);

        mvc.perform(get("/api/reports/" + lost.getId() + "/details").with(user(OWNER).roles("STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.removalReason").value("Fake report"));
        mvc.perform(get("/api/reports/" + lost.getId() + "/details").with(user(OTHER).roles("FACULTY")))
                .andExpect(status().isNotFound());
    }

    @Test
    void authorCannotEditOrWithdrawARemovedReport() throws Exception {
        remove(lost, "Fake report");
        mvc.perform(post("/api/reports/" + lost.getId() + "/withdraw").with(user(OWNER).roles("STUDENT")).with(csrf()))
                .andExpect(status().isConflict());
    }
}
