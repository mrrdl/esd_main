package com.esd.roomswap.dto;

/** Safe view of a student for other students (no e-mail). */
public record StudentSummary(Long id, String rollNumber, String name, String roomLabel) {}
