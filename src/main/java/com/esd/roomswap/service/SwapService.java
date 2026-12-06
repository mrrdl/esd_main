package com.esd.roomswap.service;

import com.esd.roomswap.dto.CreateSwapRequest;
import com.esd.roomswap.dto.StudentSummary;
import com.esd.roomswap.dto.SwapResponse;
import com.esd.roomswap.entity.Hostel;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.entity.SwapApplication;
import com.esd.roomswap.entity.SwapStatus;
import com.esd.roomswap.exception.BadRequestException;
import com.esd.roomswap.exception.ConflictException;
import com.esd.roomswap.exception.ForbiddenOperationException;
import com.esd.roomswap.exception.ResourceNotFoundException;
import com.esd.roomswap.repository.HostelRepository;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

@Service
public class SwapService {

    static final String AUTO_CANCEL_MSG = "Automatically cancelled: a room allocation involved in this request has changed.";

    private final SwapApplicationRepository swapRepo;
    private final HostelRepository hostelRepo;
    private final StudentRepository studentRepo;

    public SwapService(SwapApplicationRepository swapRepo, HostelRepository hostelRepo, StudentRepository studentRepo) {
        this.swapRepo = swapRepo;
        this.hostelRepo = hostelRepo;
        this.studentRepo = studentRepo;
    }

    // ------------------------------------------------------------------ queries

    /** Other students who currently hold a room and can therefore be asked for a swap. */
    @Transactional(readOnly = true)
    public List<StudentSummary> candidates(Long myId) {
        return hostelRepo.findByStudentIsNotNull().stream()
                .filter(h -> !h.getStudent().getId().equals(myId))
                .map(h -> new StudentSummary(h.getStudent().getId(), h.getStudent().getRollNumber(),
                        h.getStudent().getFullName(), h.getLabel()))
                .sorted((x, y) -> x.name().compareToIgnoreCase(y.name()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SwapResponse> outgoing(Long studentId) {
        return swapRepo.findByApplicantIdOrderByCreatedAtDesc(studentId).stream().map(Mappers::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SwapResponse> incoming(Long studentId) {
        return swapRepo.findByRecipientIdOrderByCreatedAtDesc(studentId).stream().map(Mappers::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<SwapResponse> all() {
        return swapRepo.findAllByOrderByCreatedAtDesc().stream().map(Mappers::toResponse).toList();
    }

    // ------------------------------------------------------------------ commands

    @Transactional
    public SwapResponse create(Long applicantId, CreateSwapRequest req) {
        if (applicantId.equals(req.recipientId())) {
            throw new BadRequestException("You cannot request a room swap with yourself.");
        }
        Student applicant = studentRepo.findById(applicantId)
                .orElseThrow(() -> new ResourceNotFoundException("Your student record was not found."));
        Student recipient = studentRepo.findById(req.recipientId())
                .orElseThrow(() -> new ResourceNotFoundException("The selected student was not found."));

        Hostel mine = hostelRepo.findByStudentId(applicantId)
                .orElseThrow(() -> new BadRequestException("You have no room allocated, so you cannot request a swap."));
        Hostel theirs = hostelRepo.findByStudentId(recipient.getId())
                .orElseThrow(() -> new BadRequestException("The selected student has no room allocated."));

        if (swapRepo.existsBetween(applicantId, recipient.getId(), SwapStatus.PENDING)) {
            throw new ConflictException("A pending swap request already exists between you and "
                    + recipient.getFullName() + ". Check your incoming/outgoing requests.");
        }

        SwapApplication a = new SwapApplication();
        a.setApplicant(applicant);
        a.setRecipient(recipient);
        a.setApplicantRoom(mine);
        a.setRecipientRoom(theirs);
        a.setApplicantMessage(clean(req.message()));
        a.setStatus(SwapStatus.PENDING);
        return Mappers.toResponse(swapRepo.save(a));
    }

    /**
     * Accept: swap the two room allocations and cascade-cancel every other pending
     * request that involves either student (their rooms have just changed).
     * noRollbackFor keeps the "auto-cancelled because stale" status change.
     */
    @Transactional(noRollbackFor = ConflictException.class)
    public SwapResponse accept(Long actorId, Long swapId, String message) {
        SwapApplication app = lockPending(swapId);
        requireRecipient(app, actorId);

        Long roomAId = app.getApplicantRoom().getId();
        Long roomBId = app.getRecipientRoom().getId();
        List<Hostel> locked = hostelRepo.lockByIds(List.of(roomAId, roomBId));
        Hostel roomA = locked.stream().filter(h -> h.getId().equals(roomAId)).findFirst().orElse(null);
        Hostel roomB = locked.stream().filter(h -> h.getId().equals(roomBId)).findFirst().orElse(null);

        Long applicantId = app.getApplicant().getId();
        Long recipientId = app.getRecipient().getId();
        boolean stale = roomA == null || roomB == null
                || roomA.getStudent() == null || roomB.getStudent() == null
                || !Objects.equals(roomA.getStudent().getId(), applicantId)
                || !Objects.equals(roomB.getStudent().getId(), recipientId);
        if (stale) {
            app.setStatus(SwapStatus.CANCELLED);
            app.setRecipientMessage(AUTO_CANCEL_MSG);
            swapRepo.save(app);
            throw new ConflictException("This request is no longer valid because a room allocation has changed. "
                    + "It has been cancelled.");
        }

        // Swap occupants. The occupant column is UNIQUE, so go through a NULL step and flush in order.
        Student studentA = roomA.getStudent();
        Student studentB = roomB.getStudent();
        roomA.setStudent(null);
        hostelRepo.saveAndFlush(roomA);
        roomB.setStudent(studentA);
        hostelRepo.saveAndFlush(roomB);
        roomA.setStudent(studentB);
        hostelRepo.saveAndFlush(roomA);

        app.setStatus(SwapStatus.ACCEPTED);
        app.setRecipientMessage(clean(message));
        swapRepo.save(app);

        // Cascade: other pending requests of either student are now based on outdated rooms.
        cancelPendingInvolving(List.of(applicantId, recipientId), app.getId());

        return Mappers.toResponse(app);
    }

    @Transactional
    public SwapResponse reject(Long actorId, Long swapId, String message) {
        SwapApplication app = lockPending(swapId);
        requireRecipient(app, actorId);
        app.setStatus(SwapStatus.REJECTED);
        app.setRecipientMessage(clean(message));
        return Mappers.toResponse(swapRepo.save(app));
    }

    @Transactional
    public SwapResponse cancel(Long actorId, Long swapId) {
        SwapApplication app = lockPending(swapId);
        if (!app.getApplicant().getId().equals(actorId)) {
            throw new ForbiddenOperationException("Only the student who sent the request can cancel it.");
        }
        app.setStatus(SwapStatus.CANCELLED);
        return Mappers.toResponse(swapRepo.save(app));
    }

    /** Cancels all pending requests that involve any of the given students (except one id). */
    @Transactional
    public void cancelPendingInvolving(Collection<Long> studentIds, Long excludeId) {
        if (studentIds == null || studentIds.isEmpty()) {
            return;
        }
        List<SwapApplication> stale = swapRepo.findPendingInvolving(studentIds, excludeId, SwapStatus.PENDING);
        for (SwapApplication s : stale) {
            s.setStatus(SwapStatus.CANCELLED);
            s.setRecipientMessage(AUTO_CANCEL_MSG);
        }
        swapRepo.saveAll(stale);
    }

    // ------------------------------------------------------------------ helpers

    private SwapApplication lockPending(Long swapId) {
        SwapApplication app = swapRepo.findByIdForUpdate(swapId)
                .orElseThrow(() -> new ResourceNotFoundException("Swap request not found."));
        if (app.getStatus() != SwapStatus.PENDING) {
            throw new ConflictException("This request has already been " + app.getStatus().name().toLowerCase() + ".");
        }
        return app;
    }

    private void requireRecipient(SwapApplication app, Long actorId) {
        if (!app.getRecipient().getId().equals(actorId)) {
            throw new ForbiddenOperationException("Only the student who received the request can respond to it.");
        }
    }

    private String clean(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }
}
