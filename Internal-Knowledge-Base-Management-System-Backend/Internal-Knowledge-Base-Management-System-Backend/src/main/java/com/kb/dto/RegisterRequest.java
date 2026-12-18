package com.kb.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank(message = "Name must be at least 2 characters")
        @Size(min = 2, max = 80, message = "Name must be at least 2 characters")
        String name,

        @NotBlank(message = "Please enter a valid email address")
        @Email(message = "Please enter a valid email address")
        @Size(max = 160, message = "Email is too long")
        String email,

        @NotBlank(message = "Password must be at least 6 characters")
        @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
        String password) {
}
