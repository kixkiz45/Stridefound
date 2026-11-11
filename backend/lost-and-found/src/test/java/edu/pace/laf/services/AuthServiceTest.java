package edu.pace.laf.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import edu.pace.laf.dto.RegisterRequest;
import edu.pace.laf.dto.UserResponse;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.exceptions.DuplicateEmailException;
import edu.pace.laf.exceptions.InvalidEmailDomainException;
import edu.pace.laf.exceptions.InvalidRegistrationException;
import edu.pace.laf.repositories.UserRepository;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, "@pace.edu");
    }

    @Test
    void registerSucceedsWithHashedPasswordAndNoPasswordInResponse() {
        RegisterRequest request = new RegisterRequest("Jane Student", "jane@pace.edu", "password123",
                UserType.STUDENT);
        when(userRepository.existsByEmail("jane@pace.edu")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(1L);
            return user;
        });

        UserResponse response = authService.register(request);

        assertThat(response.email()).isEqualTo("jane@pace.edu");
        assertThat(response.userType()).isEqualTo(UserType.STUDENT);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("hashed-password");
    }

    @Test
    void registerRejectsNonUniversityEmail() {
        RegisterRequest request = new RegisterRequest("Jane Student", "jane@gmail.com", "password123",
                UserType.STUDENT);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(InvalidEmailDomainException.class);
    }

    @Test
    void registerRejectsDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("Jane Student", "jane@pace.edu", "password123",
                UserType.STUDENT);
        when(userRepository.existsByEmail("jane@pace.edu")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(DuplicateEmailException.class);
    }

    @Test
    void registerRejectsAdminSelfRegistration() {
        RegisterRequest request = new RegisterRequest("Jane Admin", "jane@pace.edu", "password123",
                UserType.ADMIN);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(InvalidRegistrationException.class);
    }
}
