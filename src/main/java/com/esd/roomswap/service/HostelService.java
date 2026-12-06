package com.esd.roomswap.service;

import com.esd.roomswap.dto.RoomRequest;
import com.esd.roomswap.dto.RoomResponse;
import com.esd.roomswap.entity.Hostel;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.exception.ConflictException;
import com.esd.roomswap.exception.ResourceNotFoundException;
import com.esd.roomswap.repository.HostelRepository;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Admin-side room management. */
@Service
public class HostelService {

    private final HostelRepository hostelRepo;
    private final StudentRepository studentRepo;
    private final SwapApplicationRepository swapRepo;
    private final SwapService swapService;

    public HostelService(HostelRepository hostelRepo, StudentRepository studentRepo,
                         SwapApplicationRepository swapRepo, SwapService swapService) {
        this.hostelRepo = hostelRepo;
        this.studentRepo = studentRepo;
        this.swapRepo = swapRepo;
        this.swapService = swapService;
    }

    @Transactional(readOnly = true)
    public List<RoomResponse> listAll() {
        return hostelRepo.findAllByOrderByNameAscRoomNumberAsc().stream().map(Mappers::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RoomResponse findForStudent(Long studentId) {
        return hostelRepo.findByStudentId(studentId).map(Mappers::toResponse).orElse(null);
    }

    @Transactional
    public RoomResponse create(RoomRequest req) {
        String name = req.name().trim();
        String roomNumber = req.roomNumber().trim();
        if (hostelRepo.existsByNameIgnoreCaseAndRoomNumberIgnoreCase(name, roomNumber)) {
            throw new ConflictException("Room " + roomNumber + " already exists in " + name + ".");
        }
        Hostel h = new Hostel();
        h.setName(name);
        h.setFloor(req.floor());
        h.setRoomNumber(roomNumber);
        h.setStudent(resolveOccupant(req.studentId(), null));
        return Mappers.toResponse(hostelRepo.save(h));
    }

    @Transactional
    public RoomResponse update(Long id, RoomRequest req) {
        Hostel h = hostelRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found."));
        String name = req.name().trim();
        String roomNumber = req.roomNumber().trim();

        boolean sameKey = h.getName().equalsIgnoreCase(name) && h.getRoomNumber().equalsIgnoreCase(roomNumber);
        if (!sameKey && hostelRepo.existsByNameIgnoreCaseAndRoomNumberIgnoreCase(name, roomNumber)) {
            throw new ConflictException("Room " + roomNumber + " already exists in " + name + ".");
        }

        Long oldOccupantId = h.getStudent() == null ? null : h.getStudent().getId();
        Student newOccupant = resolveOccupant(req.studentId(), id);
        Long newOccupantId = newOccupant == null ? null : newOccupant.getId();

        h.setName(name);
        h.setFloor(req.floor());
        h.setRoomNumber(roomNumber);
        h.setStudent(newOccupant);
        Hostel saved = hostelRepo.saveAndFlush(h);

        // Occupant changed by admin -> any pending swap involving them is now invalid (cascade).
        if (!Objects.equals(oldOccupantId, newOccupantId)) {
            List<Long> affected = new ArrayList<>();
            if (oldOccupantId != null) affected.add(oldOccupantId);
            if (newOccupantId != null) affected.add(newOccupantId);
            swapService.cancelPendingInvolving(affected, -1L);
        }
        return Mappers.toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        Hostel h = hostelRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Room not found."));
        if (h.getStudent() != null) {
            throw new ConflictException("This room is occupied. Unassign the student before deleting it.");
        }
        if (swapRepo.existsByApplicantRoomIdOrRecipientRoomId(id, id)) {
            throw new ConflictException("This room appears in swap history and cannot be deleted.");
        }
        hostelRepo.delete(h);
    }

    /** Validates the occupant: must exist and must not already hold a different room. */
    private Student resolveOccupant(Long studentId, Long currentRoomId) {
        if (studentId == null) {
            return null;
        }
        Student s = studentRepo.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student with id " + studentId + " not found."));
        hostelRepo.findByStudentId(studentId).ifPresent(existing -> {
            if (!existing.getId().equals(currentRoomId)) {
                throw new ConflictException(s.getFullName() + " already holds room " + existing.getLabel() + ".");
            }
        });
        return s;
    }
}
