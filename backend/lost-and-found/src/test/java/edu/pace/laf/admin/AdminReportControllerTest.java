package edu.pace.laf.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import edu.pace.laf.config.SecurityConfig;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.UserRepository;

@WebMvcTest(AdminReportController.class)
@Import(SecurityConfig.class)
class AdminReportControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private AdminReportService service;
    @MockitoBean private AuthenticationManager authenticationManager;
    @MockitoBean private SecurityContextRepository securityContextRepository;
    @MockitoBean private UserRepository userRepository;

    private AdminReportResponse response(ReportStatus status, String reason) {
        return new AdminReportResponse(7L, ReportSide.LOST, status, "Black wallet", "Wallet", "Black", "Leather",
                LocalDate.now(), "NYC", "Library", Instant.now(), null, "Test Owner", "owner@pace.edu", reason,
                reason == null ? null : Instant.now(), reason == null ? null : "Test Admin");
    }

    @Test
    void signedOutGets401() throws Exception {
        mockMvc.perform(get("/api/admin/reports")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/admin/reports/7/remove").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Fake\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void studentAndFacultyGet403() throws Exception {
        for (String role : new String[] { "STUDENT", "FACULTY" }) {
            mockMvc.perform(get("/api/admin/reports").with(user("u@pace.edu").roles(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(get("/api/admin/reports/7").with(user("u@pace.edu").roles(role)))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/admin/reports/7/remove").with(user("u@pace.edu").roles(role)).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Fake\"}"))
                    .andExpect(status().isForbidden());
        }
        verify(service, never()).remove(any(), any(), any());
    }

    @Test
    void adminCanListWithFilters() throws Exception {
        when(service.list("admin@pace.edu", ReportStatus.ACTIVE, ReportSide.LOST))
                .thenReturn(List.of(response(ReportStatus.ACTIVE, null)));
        mockMvc.perform(get("/api/admin/reports?status=ACTIVE&side=LOST").with(user("admin@pace.edu").roles("ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(7))
                .andExpect(jsonPath("$[0].ownerEmail").value("owner@pace.edu"));
    }

    @Test
    void badFilterValueGets400() throws Exception {
        mockMvc.perform(get("/api/admin/reports?status=NOPE").with(user("admin@pace.edu").roles("ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminCanRemoveWithReason() throws Exception {
        when(service.remove("admin@pace.edu", 7L, "Fake report"))
                .thenReturn(response(ReportStatus.REMOVED, "Fake report"));
        mockMvc.perform(post("/api/admin/reports/7/remove").with(user("admin@pace.edu").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Fake report\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REMOVED"))
                .andExpect(jsonPath("$.removalReason").value("Fake report"))
                .andExpect(jsonPath("$.removedByName").value("Test Admin"));
    }

    @Test
    void removeRequiresCsrfToken() throws Exception {
        mockMvc.perform(post("/api/admin/reports/7/remove").with(user("admin@pace.edu").roles("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Fake\"}"))
                .andExpect(status().isForbidden());
        verify(service, never()).remove(any(), any(), any());
    }

    @Test
    void blankOrMissingReasonGets400() throws Exception {
        for (String body : new String[] { "{\"reason\":\"\"}", "{\"reason\":\"   \"}", "{}" }) {
            mockMvc.perform(post("/api/admin/reports/7/remove").with(user("admin@pace.edu").roles("ADMIN")).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.reason").exists());
        }
        verify(service, never()).remove(any(), eq(7L), any());
    }

    @Test
    void notActiveGets409And404() throws Exception {
        when(service.remove(any(), eq(7L), any())).thenThrow(new AdminException(409, "Only active reports can be removed."));
        when(service.remove(any(), eq(8L), any())).thenThrow(new AdminException(404, "Report not found."));
        mockMvc.perform(post("/api/admin/reports/7/remove").with(user("admin@pace.edu").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Fake\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.message").value("Only active reports can be removed."));
        mockMvc.perform(post("/api/admin/reports/8/remove").with(user("admin@pace.edu").roles("ADMIN")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Fake\"}"))
                .andExpect(status().isNotFound());
    }
}
