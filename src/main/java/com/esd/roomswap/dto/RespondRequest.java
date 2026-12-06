package com.esd.roomswap.dto;

import jakarta.validation.constraints.Size;

public record RespondRequest(
        @Size(max = 500, message = "Message must be at most 500 characters") String message) {}
