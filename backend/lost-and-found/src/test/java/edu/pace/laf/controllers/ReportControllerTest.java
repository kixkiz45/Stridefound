package edu.pace.laf.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

import tools.jackson.databind.ObjectMapper;

import edu.pace.laf.config.SecurityConfig;
import edu.pace.laf.dto.CreateFoundReportRequest;
import edu.pace.laf.dto.CreateLostReportRequest;
import edu.pace.laf.dto.ReportResponse;
import edu.pace.laf.dto.UpdateReportRequest;
import edu.pace.laf.entities.ReportStatus;
import edu.pace.laf.exceptions.ContactMethodMissingException;
import edu.pace.laf.exceptions.NotReportOwnerException;
import edu.pace.laf.exceptions.ReportNotActiveException;
import edu.pace.laf.exceptions.ReportNotFoundException;
import edu.pace.laf.exceptions.UserNotFoundException;
import edu.pace.laf.matching.ReportSide;
import edu.pace.laf.repositories.UserRepository;
import edu.pace.laf.services.ReportService;

@WebMvcTest(ReportController.class)
@Import(SecurityConfig.class)
class ReportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReportService reportService;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private SecurityContextRepository securityContextRepository;

    @MockitoBean
    private UserRepository userRepository;

    private CreateLostReportRequest validRequest() {
        return new CreateLostReportRequest("Black wallet", "Wallet", "Black", "Leather wallet",
                LocalDate.now().minusDays(1), "Pleasantville", "Library");
    }

    private ReportResponse response(long id) {
        return new ReportResponse(id, ReportSide.LOST, ReportStatus.ACTIVE, "Black wallet", "Wallet", "Black",
                "Leather wallet", LocalDate.now().minusDays(1), "Pleasantville", "Library", Instant.now(),
                "/api/reports/" + id + "/matches", null, false, null, null, null);
    }

    private CreateFoundReportRequest foundRequest(String pickupInstructions, Boolean shareEmail) {
        return new CreateFoundReportRequest("Black wallet", "Wallet", "Black", "Leather wallet",
                LocalDate.now().minusDays(1), "Pleasantville", "Library", pickupInstructions, shareEmail);
    }

    private ReportResponse foundResponse(long id) {
        return new ReportResponse(id, ReportSide.FOUND, ReportStatus.ACTIVE, "Black wallet", "Wallet", "Black",
                "Leather wallet", LocalDate.now().minusDays(1), "Pleasantville", "Library", Instant.now(),
                "/api/reports/" + id + "/matches", "Front desk", true, null, null, null);
    }

    @Test
    void createFoundReportWithPickupInstructionsReturns201() throws Exception {
        when(reportService.createFoundReport(eq("jane@pace.edu"), any())).thenReturn(foundResponse(9L));

        mockMvc.perform(post("/api/reports/found")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foundRequest("Front desk", null))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/reports/9"))
                .andExpect(jsonPath("$.side").value("FOUND"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.matchesLink").value("/api/reports/9/matches"));
    }

    @Test
    void createFoundReportWithEmailConsentOnlyReturns201() throws Exception {
        when(reportService.createFoundReport(eq("jane@pace.edu"), any())).thenReturn(foundResponse(10L));

        mockMvc.perform(post("/api/reports/found")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foundRequest(null, true))))
                .andExpect(status().isCreated());
    }

    @Test
    void createFoundReportWithoutPickupOrConsentReturns400WithContactMethodError() throws Exception {
        mockMvc.perform(post("/api/reports/found")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foundRequest("  ", false))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.contactMethodProvided").exists());
        verify(reportService, never()).createFoundReport(any(), any());
    }

    @Test
    void createFoundReportWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(post("/api/reports/found")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(foundRequest("Front desk", null))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createLostReportWithValidBodyReturns201WithLocationAndMatchesLink() throws Exception {
        when(reportService.createLostReport(eq("jane@pace.edu"), any())).thenReturn(response(5L));

        mockMvc.perform(post("/api/reports/lost")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/reports/5"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.side").value("LOST"))
                .andExpect(jsonPath("$.matchesLink").value("/api/reports/5/matches"));
    }

    @Test
    void createLostReportWithMissingFieldsReturns400WithFieldErrors() throws Exception {
        CreateLostReportRequest request = new CreateLostReportRequest("", "Wallet", "Black", "Leather wallet",
                LocalDate.now(), "Pleasantville", "Library");

        mockMvc.perform(post("/api/reports/lost")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.itemName").exists());
        verify(reportService, never()).createLostReport(any(), any());
    }

    @Test
    void createLostReportWithFutureDateReturns400() throws Exception {
        CreateLostReportRequest request = new CreateLostReportRequest("Black wallet", "Wallet", "Black",
                "Leather wallet", LocalDate.now().plusDays(1), "Pleasantville", "Library");

        mockMvc.perform(post("/api/reports/lost")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.date").exists());
    }

    @Test
    void createLostReportWithMalformedDateReturns400() throws Exception {
        String body = """
                {"itemName":"Black wallet","category":"Wallet","color":"Black","description":"Leather wallet",
                 "date":"not-a-date","campus":"Pleasantville","place":"Library"}
                """;

        mockMvc.perform(post("/api/reports/lost")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed request body"));
    }

    @Test
    void createLostReportWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(post("/api/reports/lost")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createLostReportForDeletedUserReturns401() throws Exception {
        when(reportService.createLostReport(eq("ghost@pace.edu"), any()))
                .thenThrow(new UserNotFoundException("No user found for the current session"));

        mockMvc.perform(post("/api/reports/lost")
                        .with(user("ghost@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getMyReportsReturnsCurrentUsersReports() throws Exception {
        when(reportService.getMyReports("jane@pace.edu")).thenReturn(List.of(response(2L), response(1L)));

        mockMvc.perform(get("/api/reports/mine").with(user("jane@pace.edu")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(2));
    }

    @Test
    void getMyReportsWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(get("/api/reports/mine"))
                .andExpect(status().isUnauthorized());
    }

    private UpdateReportRequest updateRequest(String pickupInstructions, Boolean shareEmail) {
        return new UpdateReportRequest("Blue backpack", "Bag", "Blue", "Backpack with a key ring",
                LocalDate.now().minusDays(1), "NYC", "Student Center", pickupInstructions, shareEmail);
    }

    @Test
    void updateReportWithValidBodyReturns200WithUpdatedReport() throws Exception {
        when(reportService.updateReport(eq("jane@pace.edu"), eq(5L), any())).thenReturn(response(5L));

        mockMvc.perform(put("/api/reports/5")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest(null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void updateReportWithMissingFieldsReturns400WithFieldErrors() throws Exception {
        UpdateReportRequest request = new UpdateReportRequest("", "Bag", "Blue", "Backpack",
                LocalDate.now(), "NYC", "Student Center", null, null);

        mockMvc.perform(put("/api/reports/5")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.itemName").exists());
        verify(reportService, never()).updateReport(any(), any(), any());
    }

    @Test
    void updateReportWithFutureDateReturns400() throws Exception {
        UpdateReportRequest request = new UpdateReportRequest("Blue backpack", "Bag", "Blue", "Backpack",
                LocalDate.now().plusDays(1), "NYC", "Student Center", null, null);

        mockMvc.perform(put("/api/reports/5")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.date").exists());
    }

    @Test
    void updateReportForMissingReportReturns404() throws Exception {
        when(reportService.updateReport(eq("jane@pace.edu"), eq(99L), any()))
                .thenThrow(new ReportNotFoundException("No report found with id 99"));

        mockMvc.perform(put("/api/reports/99")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest(null, null))))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateReportForAnotherUsersReportReturns403() throws Exception {
        when(reportService.updateReport(eq("jane@pace.edu"), eq(5L), any()))
                .thenThrow(new NotReportOwnerException("You can only edit or withdraw your own reports"));

        mockMvc.perform(put("/api/reports/5")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest(null, null))))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateReportForNonActiveReportReturns409() throws Exception {
        when(reportService.updateReport(eq("jane@pace.edu"), eq(5L), any()))
                .thenThrow(new ReportNotActiveException("Only Active reports can be edited or withdrawn"));

        mockMvc.perform(put("/api/reports/5")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest(null, null))))
                .andExpect(status().isConflict());
    }

    @Test
    void updateReportForFoundReportWithoutContactMethodReturns400() throws Exception {
        when(reportService.updateReport(eq("jane@pace.edu"), eq(5L), any()))
                .thenThrow(new ContactMethodMissingException(
                        "Provide pickup instructions or agree to share your university email"));

        mockMvc.perform(put("/api/reports/5")
                        .with(user("jane@pace.edu"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest(null, false))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void updateReportWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(put("/api/reports/5")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest(null, null))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void withdrawReportReturns200WithWithdrawnStatus() throws Exception {
        ReportResponse withdrawn = new ReportResponse(5L, ReportSide.LOST, ReportStatus.WITHDRAWN, "Black wallet",
                "Wallet", "Black", "Leather wallet", LocalDate.now().minusDays(1), "Pleasantville", "Library",
                Instant.now(), "/api/reports/5/matches", null, false, null, null, null);
        when(reportService.withdrawReport("jane@pace.edu", 5L)).thenReturn(withdrawn);

        mockMvc.perform(post("/api/reports/5/withdraw")
                        .with(user("jane@pace.edu"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("WITHDRAWN"));
    }

    @Test
    void withdrawReportForMissingReportReturns404() throws Exception {
        when(reportService.withdrawReport("jane@pace.edu", 99L))
                .thenThrow(new ReportNotFoundException("No report found with id 99"));

        mockMvc.perform(post("/api/reports/99/withdraw")
                        .with(user("jane@pace.edu"))
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void withdrawReportForAnotherUsersReportReturns403() throws Exception {
        when(reportService.withdrawReport("jane@pace.edu", 5L))
                .thenThrow(new NotReportOwnerException("You can only edit or withdraw your own reports"));

        mockMvc.perform(post("/api/reports/5/withdraw")
                        .with(user("jane@pace.edu"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void withdrawReportForNonActiveReportReturns409() throws Exception {
        when(reportService.withdrawReport("jane@pace.edu", 5L))
                .thenThrow(new ReportNotActiveException("Only Active reports can be edited or withdrawn"));

        mockMvc.perform(post("/api/reports/5/withdraw")
                        .with(user("jane@pace.edu"))
                        .with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void withdrawReportWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(post("/api/reports/5/withdraw").with(csrf()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void withdrawReportWithoutCsrfTokenReturns403() throws Exception {
        mockMvc.perform(post("/api/reports/5/withdraw").with(user("jane@pace.edu")))
                .andExpect(status().isForbidden());
    }
}
