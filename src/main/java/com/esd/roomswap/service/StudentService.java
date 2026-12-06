package com.esd.roomswap.service;

import com.esd.roomswap.dto.StudentRequest;
import com.esd.roomswap.dto.StudentResponse;
import com.esd.roomswap.entity.Hostel;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.exception.ConflictException;
import com.esd.roomswap.exception.ResourceNotFoundException;
import com.esd.roomswap.repository.AdminRepository;
import com.esd.roomswap.repository.HostelRepository;
import com.esd.roomswap.repository.StudentRepository;
import com.esd.roomswap.repository.SwapApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Admin-side student management. */
@Service
public class StudentService {

    private final StudentRepository studentRepo;
    private final AdminRepository adminRepo;
    private final HostelRepository hostelRepo;
    private final SwapApplicationRepository swapRepo;

    public StudentService(StudentRepository studentRepo, AdminRepository adminRepo,
                          HostelRepository hostelRepo, SwapApplicationRepository swapRepo) {
        this.studentRepo = studentRepo;
        this.adminRepo = adminRepo;
        this.hostelRepo = hostelRepo;
        this.swapRepo = swapRepo;
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> listAll() {
        Map<Long, String> roomByStudent = new HashMap<>();
        for (Hostel h : hostelRepo.findByStudentIsNotNull()) {
            roomByStudent.put(h.getStudent().getId(), h.getLabel());
        }
        return studentRepo.findAll().stream()
                .map(s -> toResponse(s, roomByStudent.get(s.getId())))
                .toList();
    }

    @Transactional
    public StudentResponse create(StudentRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        String roll = req.rollNumber().trim();
        if (studentRepo.existsByRollNumberIgnoreCase(roll)) {
            throw new ConflictException("A student with roll number " + roll + " already exists.");
        }
        if (studentRepo.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A student with email " + email + " already exists.");
        }
        if (adminRepo.findByEmailIgnoreCase(email).isPresent()) {
            throw new ConflictException("This email belongs to an admin account. Use a separate email for students.");
        }
        Student s = new Student();
        s.setRollNumber(roll);
        s.setFirstName(req.firstName().trim());
        s.setLastName(req.lastName().trim());
        s.setEmail(email);
        return toResponse(studentRepo.save(s), null);
    }

    @Transactional
    public void delete(Long id) {
        Student s = studentRepo.findById(id).orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        if (hostelRepo.findByStudentId(id).isPresent()) {
            throw new ConflictException("This student holds a room. Unassign the room before deleting the student.");
        }
        if (swapRepo.existsByApplicantIdOrRecipientId(id, id)) {
            throw new ConflictException("This student appears in swap history and cannot be deleted.");
        }
        studentRepo.delete(s);
    }

    private StudentResponse toResponse(Student s, String roomLabel) {
        return new StudentResponse(s.getId(), s.getRollNumber(), s.getFirstName(), s.getLastName(), s.getEmail(), roomLabel);
    }
}
