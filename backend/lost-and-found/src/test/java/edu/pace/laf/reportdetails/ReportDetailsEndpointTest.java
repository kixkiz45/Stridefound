package edu.pace.laf.reportdetails;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Instant;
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
import edu.pace.laf.entities.*;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.*;
import jakarta.persistence.EntityManager;

// Runs against the real controllers, security filters and an isolated H2 database.
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:us7_endpoint_tests;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa", "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop"})
@AutoConfigureMockMvc
@Transactional
class ReportDetailsEndpointTest {
    private static final String OWNER = "us7-author@pace.edu";
    private static final String OTHER = "us7-reader@pace.edu";
    private static final Instant OLD_DATE = Instant.parse("2026-09-10T12:00:00Z");
    @Autowired private MockMvc mvc;
    @Autowired private ReportRepository reports;
    @Autowired private UserRepository users;
    @Autowired private EntityManager em;
    private User author;
    private User reader;
    private Report found;
    private Report lost;

    @BeforeEach void seed() {
        author = users.saveAndFlush(User.builder().name("Test author").email(OWNER)
            .passwordHash("do-not-expose-this-hash").userType(UserType.FACULTY).build());
        reader = users.saveAndFlush(User.builder().name("Test reader").email(OTHER)
            .passwordHash("another-private-hash").userType(UserType.STUDENT).build());
        found = reports.saveAndFlush(item(author, ReportSide.FOUND)
            .pickupInstructions("Use the instructions posted by the finder.").shareEmail(false).build());
        lost = reports.saveAndFlush(item(reader, ReportSide.LOST).build());
    }

    @Test void signedOutCannotReadOrResolve() throws Exception {
        mvc.perform(get(details(found))).andExpect(status().isUnauthorized());
        mvc.perform(post(resolve(found)).with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test void showsPickupInstructionsButNotUnsharedEmail() throws Exception {
        String body = mvc.perform(get(details(found)).with(user(OTHER)))
            .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(jsonPath("$.pickupInstructions").value("Use the instructions posted by the finder."))
            .andExpect(jsonPath("$.contactEmail").doesNotExist())
            .andExpect(jsonPath("$.isOwner").value(false)).andExpect(jsonPath("$.canResolve").value(false))
            .andExpect(jsonPath("$.owner").doesNotExist()).andExpect(jsonPath("$.passwordHash").doesNotExist())
            .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain(OWNER, "do-not-expose-this-hash");
    }

    @Test void consentedEmailIsAvailableOnDetailsOnly() throws Exception {
        found.setShareEmail(true); reports.saveAndFlush(found);
        mvc.perform(get(details(found)).with(user(OTHER))).andExpect(status().isOk())
            .andExpect(jsonPath("$.contactEmail").value(OWNER));
        for (String route : new String[]{"/api/reports", "/api/reports/" + found.getId(),
                "/api/reports/" + lost.getId() + "/matches"}) {
            String body = mvc.perform(get(route).with(user(OTHER))).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
            assertThat(body).doesNotContain(OWNER, "contactEmail", "pickupInstructions", "passwordHash");
        }
    }

    @Test void emailOnlyFoundReportHasAValidReturnOption() throws Exception {
        found.setShareEmail(true); found.setPickupInstructions(null); reports.saveAndFlush(found);
        mvc.perform(get(details(found)).with(user(OTHER))).andExpect(status().isOk())
            .andExpect(jsonPath("$.contactEmail").value(OWNER)).andExpect(jsonPath("$.pickupInstructions").doesNotExist());
    }

    @Test void changingConsentIsReflectedOnNextRequest() throws Exception {
        found.setShareEmail(true); reports.saveAndFlush(found);
        mvc.perform(get(details(found)).with(user(OTHER))).andExpect(jsonPath("$.contactEmail").value(OWNER));
        found.setShareEmail(false); reports.saveAndFlush(found);
        String body = mvc.perform(get(details(found)).with(user(OTHER))).andExpect(status().isOk())
            .andExpect(jsonPath("$.contactEmail").doesNotExist()).andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain(OWNER);
    }

    @Test void lostReportsDoNotExposeContactFieldsEvenIfStored() throws Exception {
        lost.setShareEmail(true); lost.setPickupInstructions("Old imported content"); reports.saveAndFlush(lost);
        mvc.perform(get(details(lost)).with(user(OWNER))).andExpect(status().isOk())
            .andExpect(jsonPath("$.contactEmail").doesNotExist()).andExpect(jsonPath("$.pickupInstructions").doesNotExist());
    }

    @Test void ownerSeesResolveActionButOtherUsersDoNot() throws Exception {
        mvc.perform(get(details(found)).with(user(OWNER))).andExpect(jsonPath("$.isOwner").value(true))
            .andExpect(jsonPath("$.canResolve").value(true));
        mvc.perform(get(details(found)).with(user(OTHER))).andExpect(jsonPath("$.isOwner").value(false))
            .andExpect(jsonPath("$.canResolve").value(false));
    }

    @Test void otherUserCannotResolveEvenWhenSendingAnOwnerId() throws Exception {
        mvc.perform(post(resolve(found)).with(user(OTHER)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"ownerId\":" + author.getId() + ",\"status\":\"RESOLVED\"}"))
            .andExpect(status().isForbidden());
        em.clear();
        assertThat(reports.findById(found.getId()).orElseThrow().getStatus()).isEqualTo(ReportStatus.ACTIVE);
    }

    @Test void resolvingRequiresTheExistingCsrfToken() throws Exception {
        mvc.perform(post(resolve(found)).with(user(OWNER))).andExpect(status().isForbidden());
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf().useInvalidToken()))
            .andExpect(status().isForbidden());
    }

    @Test void ownerCanResolveAndTheDateIsStoredInDatabaseAndHistory() throws Exception {
        Instant before = Instant.now().minusSeconds(1);
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf()))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESOLVED"))
            .andExpect(jsonPath("$.resolvedAt").isNotEmpty()).andExpect(jsonPath("$.canResolve").value(false));
        em.flush(); em.clear();
        Report saved = reports.findById(found.getId()).orElseThrow();
        assertThat(saved.getResolvedAt()).isAfter(before);
        assertThat(saved.getResolvedAt().getNano() % 1000).isZero();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        mvc.perform(get("/api/reports/mine").with(user(OWNER))).andExpect(status().isOk())
            .andExpect(jsonPath("$[0].status").value("RESOLVED"))
            .andExpect(jsonPath("$[0].resolvedAt").isNotEmpty());
    }

    @Test void resolvingOneReportDoesNotCloseTheOtherOrDeleteHistory() throws Exception {
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isOk());
        em.clear();
        assertThat(reports.findById(lost.getId()).orElseThrow().getStatus()).isEqualTo(ReportStatus.ACTIVE);
        assertThat(reports.findById(found.getId())).isPresent();
    }

    @Test void resolvedReportsLeaveBrowseAndPossibleMatches() throws Exception {
        mvc.perform(get("/api/reports/" + lost.getId() + "/matches").with(user(OTHER)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.matches.length()").value(1));
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isOk());
        mvc.perform(get("/api/reports").with(user(OTHER)).param("side", "FOUND"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/reports/" + lost.getId() + "/matches").with(user(OTHER)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.matches").isEmpty());
    }

    @Test void onlyOwnerCanReadTheResolvedReportAndContactIsHidden() throws Exception {
        found.setShareEmail(true); reports.saveAndFlush(found);
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(details(found)).with(user(OWNER))).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RESOLVED"))
            .andExpect(jsonPath("$.contactEmail").doesNotExist()).andExpect(jsonPath("$.pickupInstructions").doesNotExist());
        mvc.perform(get(details(found)).with(user(OTHER))).andExpect(status().isNotFound());
    }

    @Test void repeatedResolveIsSafeAndKeepsTheFirstDate() throws Exception {
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isOk());
        em.flush(); em.clear();
        Instant first = reports.findById(found.getId()).orElseThrow().getResolvedAt();
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isOk());
        em.clear();
        assertThat(reports.findById(found.getId()).orElseThrow().getResolvedAt()).isEqualTo(first);
    }

    @Test void anotherUserCannotRetryAnAlreadyResolvedReport() throws Exception {
        found.setStatus(ReportStatus.RESOLVED); found.setResolvedAt(OLD_DATE); reports.saveAndFlush(found);
        mvc.perform(post(resolve(found)).with(user(OTHER)).with(csrf())).andExpect(status().isForbidden());
    }

    @Test void withdrawnAndRemovedReportsCannotBeResolvedOrReadByOthers() throws Exception {
        for (ReportStatus status : new ReportStatus[]{ReportStatus.WITHDRAWN, ReportStatus.REMOVED}) {
            found.setStatus(status); reports.saveAndFlush(found);
            mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isConflict());
            mvc.perform(get(details(found)).with(user(OTHER))).andExpect(status().isNotFound());
            mvc.perform(get(details(found)).with(user(OWNER))).andExpect(status().isOk())
                .andExpect(jsonPath("$.canResolve").value(false));
        }
    }

    @Test void legacyResolvedReportKeepsItsUnknownDate() throws Exception {
        found.setStatus(ReportStatus.RESOLVED); found.setResolvedAt(null); reports.saveAndFlush(found);
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isOk())
            .andExpect(jsonPath("$.resolvedAt").doesNotExist());
    }

    @Test void invalidOrMissingIdsReturnClearClientErrors() throws Exception {
        for (String id : new String[]{"0", "-1", "abc", "99999999999999999999999999999"}) {
            mvc.perform(get("/api/reports/" + id + "/details").with(user(OWNER))).andExpect(status().isBadRequest());
            mvc.perform(post("/api/reports/" + id + "/resolve").with(user(OWNER)).with(csrf()))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/reports/9223372036854775807/details").with(user(OWNER))).andExpect(status().isNotFound());
        mvc.perform(post("/api/reports/9223372036854775807/resolve").with(user(OWNER)).with(csrf()))
            .andExpect(status().isNotFound());
    }

    @Test void staleAccountSessionIsRejected() throws Exception {
        mvc.perform(get(details(found)).with(user("missing@pace.edu"))).andExpect(status().isUnauthorized());
        mvc.perform(post(resolve(found)).with(user("missing@pace.edu")).with(csrf())).andExpect(status().isUnauthorized());
    }

    @Test void frontendOriginCanPostUsingExistingCors() throws Exception {
        mvc.perform(options(resolve(found)).header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "X-XSRF-TOKEN"))
            .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test void savedFoundReportConsentFlowsThroughTheExistingFormEndpoint() throws Exception {
        var created = mvc.perform(post("/api/reports/found").with(user(OWNER)).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"itemName":"US7 consent wallet","category":"Wallet","color":"Black","description":"Test",
                 "date":"2020-09-01","campus":"NYC","place":"Library","shareEmail":true}
                """))
            .andExpect(status().isCreated()).andReturn();
        String location = created.getResponse().getHeader("Location");
        mvc.perform(get(location + "/details").with(user(OTHER))).andExpect(status().isOk())
            .andExpect(jsonPath("$.contactEmail").value(OWNER));
    }

    @Test void realLoginSessionCanResolveItsOwnReportAndLogout() throws Exception {
        String email = "us7-session@pace.edu";
        String password = "US7-test-only-password";
        mvc.perform(post("/api/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"name\":\"Session User\",\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"userType\":\"STUDENT\"}"))
            .andExpect(status().isCreated());
        var login = mvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
            .andExpect(status().isOk()).andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();
        var created = mvc.perform(post("/api/reports/lost").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("""
                {"itemName":"Session wallet","category":"Wallet","color":"Black","description":"Test",
                 "date":"2020-09-01","campus":"NYC","place":"Library"}
                """))
            .andExpect(status().isCreated()).andReturn();
        String location = created.getResponse().getHeader("Location");
        mvc.perform(post(location + "/resolve").session(session).with(csrf())).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("RESOLVED"));
        mvc.perform(get(location + "/details").session(session)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
        mvc.perform(get(location + "/details")).andExpect(status().isUnauthorized());
    }

    @Test void resolvedReportsCannotBeEditedOrWithdrawn() throws Exception {
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isOk());
        mvc.perform(post("/api/reports/" + found.getId() + "/withdraw").with(user(OWNER)).with(csrf()))
            .andExpect(status().isConflict());
        mvc.perform(put("/api/reports/" + found.getId()).with(user(OWNER)).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"itemName":"Changed wallet","category":"Wallet","color":"Black","description":"Test",
                 "date":"2020-09-01","campus":"NYC","place":"Library","pickupInstructions":"Meet the finder.","shareEmail":false}
                """))
            .andExpect(status().isConflict());
        em.clear();
        Report saved = reports.findById(found.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(saved.getItemName()).isEqualTo("Black wallet");
        assertThat(saved.getResolvedAt()).isNotNull();
    }

    @Test void withdrawingFirstPreventsResolution() throws Exception {
        mvc.perform(post("/api/reports/" + found.getId() + "/withdraw").with(user(OWNER)).with(csrf()))
            .andExpect(status().isOk());
        mvc.perform(post(resolve(found)).with(user(OWNER)).with(csrf())).andExpect(status().isConflict());
        em.clear();
        Report saved = reports.findById(found.getId()).orElseThrow();
        assertThat(saved.getStatus()).isEqualTo(ReportStatus.WITHDRAWN);
        assertThat(saved.getResolvedAt()).isNull();
    }

    @Test void editingConsentChangesWhatOtherUsersCanRead() throws Exception {
        found.setShareEmail(true);
        reports.saveAndFlush(found);
        mvc.perform(put("/api/reports/" + found.getId()).with(user(OWNER)).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("""
                {"itemName":"Black wallet","category":"Wallet","color":"Black","description":"Test",
                 "date":"2020-09-01","campus":"NYC","place":"Library","pickupInstructions":"Arrange pickup with the finder.","shareEmail":false}
                """))
            .andExpect(status().isOk());
        mvc.perform(get(details(found)).with(user(OTHER))).andExpect(status().isOk())
            .andExpect(jsonPath("$.contactEmail").doesNotExist())
            .andExpect(jsonPath("$.pickupInstructions").value("Arrange pickup with the finder."));
    }

    private Report.ReportBuilder item(User owner, ReportSide side) {
        return Report.builder().owner(owner).side(side).status(ReportStatus.ACTIVE).itemName("Black wallet")
            .category("Wallet").color("Black").description("Black leather wallet").eventDate(LocalDate.now().minusDays(1))
            .campus("NYC").place("Library");
    }
    private String details(Report report) { return "/api/reports/" + report.getId() + "/details"; }
    private String resolve(Report report) { return "/api/reports/" + report.getId() + "/resolve"; }
}
