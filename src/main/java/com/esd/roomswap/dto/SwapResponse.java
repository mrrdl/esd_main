package com.esd.roomswap.dto;

import java.time.LocalDateTime;

public record SwapResponse(Long id,
                           Long applicantId, String applicantName, String applicantRollNumber, String applicantRoom,
                           Long recipientId, String recipientName, String recipientRollNumber, String recipientRoom,
                           String applicantMessage, String recipientMessage, String status,
                           LocalDateTime createdAt, LocalDateTime updatedAt) {}
