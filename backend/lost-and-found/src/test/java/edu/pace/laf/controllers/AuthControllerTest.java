package edu.pace.laf.controllers;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentMatchers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.DeferredSecurityContext;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.databind.ObjectMapper;

import edu.pace.laf.config.SecurityConfig;
import edu.pace.laf.dto.LoginRequest;
import edu.pace.laf.dto.RegisterRequest;
import edu.pace.laf.dto.UserResponse;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.exceptions.DuplicateEmailException;
import edu.pace.laf.exceptions.InvalidEmailDomainException;
import edu.pace.laf.repositories.UserRepository;
import edu.pace.laf.services.AuthService;

import static org.mockito.Mockito.when;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private AuthenticationManager authenticationManager;

    @MockitoBean
    private SecurityContextRepository securityContextRepository;

    @MockitoBean
    private UserRepository userRepository;

    /**
     * The mocked {@link SecurityContextRepository}'s default {@code loadDeferredContext} must
     * still return a Supplier (never null) for {@code SecurityContextHolderFilter} to run.
     */
    @BeforeEach
    void stubDeferredSecurityContext() {
        when(securityContextRepository.loadDeferredContext(ArgumentMatchers.any(HttpServletRequest.class)))
                .thenReturn(new DeferredSecurityContext() {
                    @Override
                    public SecurityContext get() {
                        return SecurityContextHolder.createEmptyContext();
                    }

                    @Override
                    public boolean isGenerated() {
                        return true;
                    }
                });
    }

    @Test
    void registerWithValidBodyReturns201WithoutPassword() throws Exception {
        RegisterRequest request = new RegisterRequest("Jane Student", "jane@pace.edu", "password123",
                UserType.STUDENT);
        UserResponse response = new UserResponse(1L, "Jane Student", "jane@pace.edu", UserType.STUDENT,
                Instant.now());
        when(authService.register(ArgumentMatchers.any())).thenReturn(response);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.password").doesNotExist())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registerWithBlankNameReturns400() throws Exception {
        RegisterRequest request = new RegisterRequest("", "jane@pace.edu", "password123", UserType.STUDENT);

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registerWithNonUniversityEmailReturns400() throws Exception {
        RegisterRequest request = new RegisterRequest("Jane Student", "jane@gmail.com", "password123",
                UserType.STUDENT);
        when(authService.register(ArgumentMatchers.any()))
                .thenThrow(new InvalidEmailDomainException("must be a university email"));

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registerWithDuplicateEmailReturns409() throws Exception {
        RegisterRequest request = new RegisterRequest("Jane Student", "jane@pace.edu", "password123",
                UserType.STUDENT);
        when(authService.register(ArgumentMatchers.any()))
                .thenThrow(new DuplicateEmailException("already exists"));

        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict());
    }

    @Test
    void loginWithCorrectCredentialsReturns200() throws Exception {
        LoginRequest request = new LoginRequest("jane@pace.edu", "password123");
        User user = User.builder().id(1L).name("Jane Student").email("jane@pace.edu")
                .passwordHash("hash").userType(UserType.STUDENT).createdAt(Instant.now()).build();
        when(authenticationManager.authenticate(ArgumentMatchers.any()))
                .thenReturn(new TestingAuthenticationToken("jane@pace.edu", "password123"));
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(user));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        LoginRequest request = new LoginRequest("jane@pace.edu", "wrong-password");
        when(authenticationManager.authenticate(ArgumentMatchers.any()))
                .thenThrow(new BadCredentialsException("bad credentials"));

        mockMvc.perform(post("/api/auth/login")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWithoutAuthenticationReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meWhenAuthenticatedReturns200() throws Exception {
        User user = User.builder().id(1L).name("Jane Student").email("jane@pace.edu")
                .passwordHash("hash").userType(UserType.STUDENT).createdAt(Instant.now()).build();
        when(userRepository.findByEmail("jane@pace.edu")).thenReturn(Optional.of(user));

        mockMvc.perform(get("/api/auth/me").with(user("jane@pace.edu")))
                .andExpect(status().isOk());
    }

    @Test
    void unauthenticatedAccessToReportsIsRejected() throws Exception {
        mockMvc.perform(get("/api/reports/anything"))
                .andExpect(status().isUnauthorized());
    }
}
