package edu.pace.laf.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import edu.pace.laf.config.AdminBootstrap;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.repositories.UserRepository;

class AdminBootstrapTest {
    private final UserRepository users = mock(UserRepository.class);

    private User student() {
        return User.builder().id(1L).name("Test Student").email("boss@pace.edu").passwordHash("x")
                .userType(UserType.STUDENT).build();
    }

    @Test
    void promotesTheConfiguredUser() {
        User user = student();
        when(users.findByEmail("boss@pace.edu")).thenReturn(Optional.of(user));
        new AdminBootstrap(users, " boss@pace.edu ").run();
        assertThat(user.getUserType()).isEqualTo(UserType.ADMIN);
        verify(users).save(user);
    }

    @Test
    void blankPropertyDoesNothing() {
        new AdminBootstrap(users, "").run();
        new AdminBootstrap(users, null).run();
        verify(users, never()).findByEmail(any());
    }

    @Test
    void unknownEmailDoesNothing() {
        when(users.findByEmail("nobody@pace.edu")).thenReturn(Optional.empty());
        new AdminBootstrap(users, "nobody@pace.edu").run();
        verify(users, never()).save(any());
    }

    @Test
    void existingAdminIsNotSavedAgain() {
        User admin = student();
        admin.setUserType(UserType.ADMIN);
        when(users.findByEmail("boss@pace.edu")).thenReturn(Optional.of(admin));
        new AdminBootstrap(users, "boss@pace.edu").run();
        verify(users, never()).save(any());
    }
}
