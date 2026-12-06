package com.esd.roomswap.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudentRequest(
        @NotBlank(message = "Roll number is required")
        @Size(max = 30, message = "Roll number must be at most 30 characters") String rollNumber,
        @NotBlank(message = "First name is required")
        @Size(max = 50, message = "First name must be at most 50 characters") String firstName,
        @NotBlank(message = "Last name is required")
        @Size(max = 50, message = "Last name must be at most 50 characters") String lastName,
        @NotBlank(message = "Email is required")
        @Email(message = "Enter a valid email address")
        @Size(max = 255, message = "Email must be at most 255 characters") String email) {}
