package com.esd.roomswap.service;

import com.esd.roomswap.dto.RoomResponse;
import com.esd.roomswap.dto.SwapResponse;
import com.esd.roomswap.entity.Hostel;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapApplication;

/** Entity -> DTO conversion. Must be called inside a transaction (lazy associations). */
final class Mappers {
    private Mappers() {}

    static RoomResponse toResponse(Hostel h) {
        Student s = h.getStudent();
        return new RoomResponse(h.getId(), h.getName(), h.getFloor(), h.getRoomNumber(), h.getLabel(),
                s == null ? null : s.getId(),
                s == null ? null : s.getFullName(),
                s == null ? null : s.getRollNumber());
    }

    static SwapResponse toResponse(SwapApplication a) {
        Student ap = a.getApplicant();
        Student re = a.getRecipient();
        return new SwapResponse(a.getId(),
                ap.getId(), ap.getFullName(), ap.getRollNumber(), a.getApplicantRoom().getLabel(),
                re.getId(), re.getFullName(), re.getRollNumber(), a.getRecipientRoom().getLabel(),
                a.getApplicantMessage(), a.getRecipientMessage(), a.getStatus().name(),
                a.getCreatedAt(), a.getUpdatedAt());
    }
}
