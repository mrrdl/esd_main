package com.esd.roomswap.dto;

public record RoomResponse(Long id, String name, Integer floor, String roomNumber, String label,
                           Long studentId, String studentName, String studentRollNumber) {}
