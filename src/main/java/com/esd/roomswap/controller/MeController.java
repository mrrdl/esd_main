package com.esd.roomswap.controller;

import com.esd.roomswap.dto.MeResponse;
import com.esd.roomswap.service.CurrentUserService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class MeController {

    private final CurrentUserService currentUser;

    public MeController(CurrentUserService currentUser) {
        this.currentUser = currentUser;
    }

    @GetMapping("/me")
    public MeResponse me(Authentication auth) {
        return currentUser.me(auth);
    }
}
