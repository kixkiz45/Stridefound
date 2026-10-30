package edu.pace.laf.browse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import edu.pace.laf.entities.Report;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.ReportRepository;
import edu.pace.laf.repositories.UserRepository;

/** Real application, real repositories, H2 and the existing SecurityConfig. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:us4_endpoint_tests;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa", "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
@Transactional
class BrowseEndpointTest {
    private static final String EMAIL = "browse-endpoint@pace.edu";
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private ReportRepository reports;
    private Report wallet;

    @BeforeEach void data() {
        User owner = users.saveAndFlush(User.builder().name("Test Student").email(EMAIL).passwordHash("never-return-this-hash")
                .userType(UserType.STUDENT).build());
        wallet = reports.saveAndFlush(Report.builder().owner(owner).side(ReportSide.LOST).status(ReportStatus.ACTIVE)
                .itemName("Black wallet").category("Wallet").color("Black").description("Small leather wallet")
                .eventDate(LocalDate.of(2026, 9, 10)).campus("NYC").place("Library").build());
    }

    @Test void signedOutCannotSearchOrReadDetails() throws Exception {
        mvc.perform(get("/api/reports")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/reports/" + wallet.getId())).andExpect(status().isUnauthorized());
    }

    @Test void signedInCanSearchSavedReports() throws Exception {
        mvc.perform(get("/api/reports").with(user(EMAIL)).param("q", "WALLET").param("campus", "NYC"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.page").value(0)).andExpect(jsonPath("$.size").value(6))
                .andExpect(jsonPath("$.items[0].itemName").value("Black wallet"));
    }

    @Test void responseNeverSerializesTheOwnerOrPassword() throws Exception {
        String body = mvc.perform(get("/api/reports").with(user(EMAIL))).andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].owner").doesNotExist())
                .andExpect(jsonPath("$.items[0].email").doesNotExist())
                .andExpect(jsonPath("$.items[0].passwordHash").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain(EMAIL, "never-return-this-hash");
        mvc.perform(get("/api/reports/" + wallet.getId()).with(user(EMAIL)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.owner").doesNotExist()).andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test void invalidDateIs400NotTheGlobal500() throws Exception {
        mvc.perform(get("/api/reports").with(user(EMAIL)).param("dateFrom", "2026-02-30"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.dateFrom").exists());
    }

    @Test void reversedRangeIs400() throws Exception {
        mvc.perform(get("/api/reports").with(user(EMAIL)).param("dateFrom", "2026-10-01").param("dateTo", "2026-09-01"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.dateTo").exists());
    }

    @Test void invalidTypeAndPageAre400() throws Exception {
        mvc.perform(get("/api/reports").with(user(EMAIL)).param("side", "ALL").param("page", "-1"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.side").exists())
                .andExpect(jsonPath("$.fieldErrors.page").exists());
    }

    @Test void emptyResultIs200NotAnError() throws Exception {
        mvc.perform(get("/api/reports").with(user(EMAIL)).param("q", "nothing-here"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty()).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test void detailMissingOrInactiveIs404() throws Exception {
        mvc.perform(get("/api/reports/9223372036854775807").with(user(EMAIL))).andExpect(status().isNotFound());
        wallet.setStatus(ReportStatus.REMOVED); reports.saveAndFlush(wallet);
        mvc.perform(get("/api/reports/" + wallet.getId()).with(user(EMAIL))).andExpect(status().isNotFound());
    }

    @Test void hugeIdGets400InsteadOf500() throws Exception {
        mvc.perform(get("/api/reports/9999999999999999999999999999").with(user(EMAIL))).andExpect(status().isBadRequest());
    }

    @Test void deletedAccountSessionIs401() throws Exception {
        mvc.perform(get("/api/reports").with(user("missing@pace.edu"))).andExpect(status().isUnauthorized());
    }

    @Test void existingMineAndMatchingRoutesAreNotShadowed() throws Exception {
        mvc.perform(get("/api/reports/mine").with(user(EMAIL))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].itemName").value("Black wallet"));
        // Matching is connected to saved reports now (Story 3), so the owner gets a normal answer.
        mvc.perform(get("/api/reports/" + wallet.getId() + "/matches").with(user(EMAIL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportId").value(wallet.getId()));
    }

    @Test void existingLostReportCreationFeedsBrowse() throws Exception {
        mvc.perform(post("/api/reports/lost").with(user(EMAIL)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"itemName":"US4 integration notebook","category":"Books","color":"Blue",
                     "description":"Saved through the existing report endpoint","date":"2026-09-01","campus":"NYC","place":"Library"}
                    """))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/reports").with(user(EMAIL)).param("q", "US4 integration notebook"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(1));
    }

    @Test void existingCsrfProtectionStillRejectsMutationsWithoutToken() throws Exception {
        mvc.perform(post("/api/reports/lost").with(user(EMAIL)).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test void localFrontendOriginIsAllowedByExistingCors() throws Exception {
        mvc.perform(options("/api/reports").header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test void realRegistrationAndLoginSessionCanBrowseAndLogout() throws Exception {
        String email = "us4-new-session@pace.edu";
        String password = "US4-test-only-54321";
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New Student\",\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"userType\":\"STUDENT\"}"))
                .andExpect(status().isCreated());
        var login = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.email").value(email));
        mvc.perform(get("/api/reports").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get("/api/reports")).andExpect(status().isUnauthorized());
    }
}
