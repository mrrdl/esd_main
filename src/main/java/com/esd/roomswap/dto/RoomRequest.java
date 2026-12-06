package com.esd.roomswap.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** studentId is optional: null means the room is vacant. */
public record RoomRequest(
        @NotBlank(message = "Hostel/block name is required")
        @Size(max = 100, message = "Name must be at most 100 characters") String name,
        @NotNull(message = "Floor is required")
        @Min(value = 0, message = "Floor must be 0 or more")
        @Max(value = 100, message = "Floor must be at most 100") Integer floor,
        @NotBlank(message = "Room number is required")
        @Size(max = 20, message = "Room number must be at most 20 characters") String roomNumber,
        Long studentId) {}
