package com.esd.roomswap.service;

import com.esd.roomswap.dto.MeResponse;
import com.esd.roomswap.entity.Admin;
import com.esd.roomswap.entity.Student;
import com.esd.roomswap.exception.ForbiddenOperationException;
import com.esd.roomswap.repository.AdminRepository;
import com.esd.roomswap.repository.StudentRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Resolves the logged-in Google e-mail to the matching application user. */
@Service
public class CurrentUserService {

    private final StudentRepository studentRepo;
    private final AdminRepository adminRepo;

    public CurrentUserService(StudentRepository studentRepo, AdminRepository adminRepo) {
        this.studentRepo = studentRepo;
        this.adminRepo = adminRepo;
    }

    @Transactional(readOnly = true)
    public Student requireStudent(Authentication auth) {
        return studentRepo.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ForbiddenOperationException(
                        "Your student account no longer exists. Please contact the hostel office."));
    }

    @Transactional(readOnly = true)
    public MeResponse me(Authentication auth) {
        boolean admin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (admin) {
            Admin a = adminRepo.findByEmailIgnoreCase(auth.getName())
                    .orElseThrow(() -> new ForbiddenOperationException("Your admin account no longer exists."));
            return new MeResponse(a.getEmail(), a.getName(), "ADMIN", null, null);
        }
        Student s = requireStudent(auth);
        return new MeResponse(s.getEmail(), s.getFullName(), "STUDENT", s.getId(), s.getRollNumber());
    }
}
