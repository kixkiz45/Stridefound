package edu.pace.laf.matching;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.repositories.UserRepository;

/**
 * Sends real HTTP requests through the team's SecurityConfig (Story 1) to the matches
 * endpoint, so the login rules are tested together with the controller.
 *
 * <p>Uses the in-memory H2 database from application.properties. Only fictional data.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class MatchesEndpointSecurityTest {

    private static final String STUDENT_EMAIL = "matching-test-student@pace.edu";
    private static final String MATCHES_URL = "/api/reports/1/matches";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @BeforeEach
    void ensureStudentAccountExists() {
        if (!users.existsByEmail(STUDENT_EMAIL)) {
            users.save(User.builder()
                    .name("Test Student")
                    .email(STUDENT_EMAIL)
                    .passwordHash("not-used-in-this-test")
                    .userType(UserType.STUDENT)
                    .build());
        }
    }

    @Test
    void signedOutRequestIsRejectedByTheLoginRules() throws Exception {
        mvc.perform(get(MATCHES_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void signedInUserGetsPastSecurityToTheEndpoint() throws Exception {
        // Until saved reports are connected (step 4), a request that reaches the
        // endpoint answers 503 with the matching message - proof it got past security.
        mvc.perform(get(MATCHES_URL).with(user(STUDENT_EMAIL)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("Matching is not connected to saved reports yet."));
    }

    @Test
    void sessionForAMissingAccountIsTreatedAsSignedOut() throws Exception {
        mvc.perform(get(MATCHES_URL).with(user("deleted-account@pace.edu")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Sign in to view possible matches."));
    }
}
