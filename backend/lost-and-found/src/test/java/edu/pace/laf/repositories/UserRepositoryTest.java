package edu.pace.laf.repositories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;

@DataJpaTest
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    private User newUser(String email) {
        return User.builder()
                .name("Jane Student")
                .email(email)
                .passwordHash("hashed-password")
                .userType(UserType.STUDENT)
                .build();
    }

    @Test
    void savingUserPersistsItAndGeneratesId() {
        User saved = userRepository.save(newUser("jane@pace.edu"));

        assertThat(saved.getId()).isNotNull();
    }

    @Test
    void findByEmailReturnsUserWhenPresent() {
        userRepository.save(newUser("jane@pace.edu"));

        Optional<User> found = userRepository.findByEmail("jane@pace.edu");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("jane@pace.edu");
    }

    @Test
    void findByEmailReturnsEmptyWhenAbsent() {
        Optional<User> found = userRepository.findByEmail("nobody@pace.edu");

        assertThat(found).isEmpty();
    }

    @Test
    void existsByEmailReflectsPresence() {
        userRepository.save(newUser("jane@pace.edu"));

        assertThat(userRepository.existsByEmail("jane@pace.edu")).isTrue();
        assertThat(userRepository.existsByEmail("nobody@pace.edu")).isFalse();
    }

    @Test
    void duplicateEmailViolatesUniqueConstraint() {
        userRepository.saveAndFlush(newUser("jane@pace.edu"));

        assertThatThrownBy(() -> userRepository.saveAndFlush(newUser("jane@pace.edu")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
