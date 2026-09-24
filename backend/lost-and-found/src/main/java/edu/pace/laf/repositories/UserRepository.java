package edu.pace.laf.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import edu.pace.laf.entities.User;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
