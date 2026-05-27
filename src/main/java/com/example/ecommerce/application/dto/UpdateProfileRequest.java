package com.example.ecommerce.application.dto;

import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @Size(max = 255, message = "Name must be at most 255 characters")
        String name
) {
}
