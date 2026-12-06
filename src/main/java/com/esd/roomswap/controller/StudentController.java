package com.esd.roomswap.controller;

import com.esd.roomswap.dto.CreateSwapRequest;
import com.esd.roomswap.dto.RespondRequest;
import com.esd.roomswap.dto.RoomResponse;
import com.esd.roomswap.dto.StudentSummary;
import com.esd.roomswap.dto.SwapResponse;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.service.CurrentUserService;
import com.esd.roomswap.service.HostelService;
import com.esd.roomswap.service.SwapService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Normal-user (ROLE_STUDENT) endpoints. Access is enforced in SecurityConfig. */
@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final CurrentUserService currentUser;
    private final HostelService hostelService;
    private final SwapService swapService;

    public StudentController(CurrentUserService currentUser, HostelService hostelService, SwapService swapService) {
        this.currentUser = currentUser;
        this.hostelService = hostelService;
        this.swapService = swapService;
    }

    @GetMapping("/room")
    public ResponseEntity<RoomResponse> myRoom(Authentication auth) {
        Student me = currentUser.requireStudent(auth);
        RoomResponse room = hostelService.findForStudent(me.getId());
        return room == null ? ResponseEntity.noContent().build() : ResponseEntity.ok(room);
    }

    @GetMapping("/candidates")
    public List<StudentSummary> candidates(Authentication auth) {
        return swapService.candidates(currentUser.requireStudent(auth).getId());
    }

    @GetMapping("/swaps/outgoing")
    public List<SwapResponse> outgoing(Authentication auth) {
        return swapService.outgoing(currentUser.requireStudent(auth).getId());
    }

    @GetMapping("/swaps/incoming")
    public List<SwapResponse> incoming(Authentication auth) {
        return swapService.incoming(currentUser.requireStudent(auth).getId());
    }

    @PostMapping("/swaps")
    @ResponseStatus(HttpStatus.CREATED)
    public SwapResponse create(Authentication auth, @Valid @RequestBody CreateSwapRequest req) {
        return swapService.create(currentUser.requireStudent(auth).getId(), req);
    }

    @PostMapping("/swaps/{id}/accept")
    public SwapResponse accept(Authentication auth, @PathVariable Long id,
                               @Valid @RequestBody(required = false) RespondRequest req) {
        return swapService.accept(currentUser.requireStudent(auth).getId(), id, req == null ? null : req.message());
    }

    @PostMapping("/swaps/{id}/reject")
    public SwapResponse reject(Authentication auth, @PathVariable Long id,
                               @Valid @RequestBody(required = false) RespondRequest req) {
        return swapService.reject(currentUser.requireStudent(auth).getId(), id, req == null ? null : req.message());
    }

    @PostMapping("/swaps/{id}/cancel")
    public SwapResponse cancel(Authentication auth, @PathVariable Long id) {
        return swapService.cancel(currentUser.requireStudent(auth).getId(), id);
    }
}
