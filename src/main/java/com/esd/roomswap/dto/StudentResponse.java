package com.esd.roomswap.dto;

public record StudentResponse(Long id, String rollNumber, String firstName, String lastName,
                              String email, String roomLabel) {}
