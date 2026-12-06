package com.esd.roomswap.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateSwapRequest(
        @NotNull(message = "Please select a student") Long recipientId,
        @Size(max = 500, message = "Message must be at most 500 characters") String message) {}
