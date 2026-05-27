package com.example.ecommerce.application.dto;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String auth0UserId,
        String name,
        String email,
        String role,
        Instant createdAt,
        Instant updatedAt
) {
}
