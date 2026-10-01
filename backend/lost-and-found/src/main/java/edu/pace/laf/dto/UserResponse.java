package edu.pace.laf.dto;

import java.time.Instant;

import edu.pace.laf.entities.User;
import edu.pace.laf.entities.UserType;

public record UserResponse(
        Long id,
        String name,
        String email,
        UserType userType,
        Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getUserType(),
                user.getCreatedAt());
    }
}
