package edu.pace.laf.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import edu.pace.laf.dto.RegisterRequest;
import edu.pace.laf.dto.UserResponse;
import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;
import edu.pace.laf.exceptions.DuplicateEmailException;
import edu.pace.laf.exceptions.InvalidEmailDomainException;
import edu.pace.laf.exceptions.InvalidRegistrationException;
import edu.pace.laf.repositories.UserRepository;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String allowedEmailDomain;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
            @Value("${app.security.allowed-email-domain}") String allowedEmailDomain) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.allowedEmailDomain = allowedEmailDomain;
    }

    public UserResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();

        if (!email.endsWith(allowedEmailDomain.toLowerCase())) {
            throw new InvalidEmailDomainException(
                    "Email must be a university email ending in " + allowedEmailDomain);
        }

        if (request.userType() == UserType.ADMIN) {
            throw new InvalidRegistrationException("Admin accounts cannot be self-registered");
        }

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException("An account with this email already exists");
        }

        User user = User.builder()
                .name(request.name())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .userType(request.userType())
                .build();

        User saved = userRepository.save(user);
        return UserResponse.from(saved);
    }
}
