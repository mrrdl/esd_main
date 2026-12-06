package com.esd.roomswap.controller;

import com.esd.roomswap.dto.RoomRequest;
import com.esd.roomswap.dto.RoomResponse;
import com.esd.roomswap.dto.StudentRequest;
import com.esd.roomswap.dto.StudentResponse;
import com.esd.roomswap.dto.SwapResponse;
import com.esd.roomswap.service.HostelService;
import com.esd.roomswap.service.StudentService;
import com.esd.roomswap.service.SwapService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Admin (ROLE_ADMIN) endpoints. Access is enforced in SecurityConfig. */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final StudentService studentService;
    private final HostelService hostelService;
    private final SwapService swapService;

    public AdminController(StudentService studentService, HostelService hostelService, SwapService swapService) {
        this.studentService = studentService;
        this.hostelService = hostelService;
        this.swapService = swapService;
    }

    // ---- students
    @GetMapping("/students")
    public List<StudentResponse> students() {
        return studentService.listAll();
    }

    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResponse createStudent(@Valid @RequestBody StudentRequest req) {
        return studentService.create(req);
    }

    @DeleteMapping("/students/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStudent(@PathVariable Long id) {
        studentService.delete(id);
    }

    // ---- rooms
    @GetMapping("/rooms")
    public List<RoomResponse> rooms() {
        return hostelService.listAll();
    }

    @PostMapping("/rooms")
    @ResponseStatus(HttpStatus.CREATED)
    public RoomResponse createRoom(@Valid @RequestBody RoomRequest req) {
        return hostelService.create(req);
    }

    @PutMapping("/rooms/{id}")
    public RoomResponse updateRoom(@PathVariable Long id, @Valid @RequestBody RoomRequest req) {
        return hostelService.update(id, req);
    }

    @DeleteMapping("/rooms/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRoom(@PathVariable Long id) {
        hostelService.delete(id);
    }

    // ---- swap applications (read-only overview)
    @GetMapping("/swaps")
    public List<SwapResponse> swaps() {
        return swapService.all();
    }
}
