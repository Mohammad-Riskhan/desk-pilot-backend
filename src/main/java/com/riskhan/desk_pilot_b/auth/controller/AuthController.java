package com.riskhan.desk_pilot_b.auth.controller;

import com.riskhan.desk_pilot_b.auth.dto.AuthResponse;
import com.riskhan.desk_pilot_b.auth.dto.CompanySignUpRequest;
import com.riskhan.desk_pilot_b.auth.dto.LoginRequest;
import com.riskhan.desk_pilot_b.auth.dto.RegisterRequest;
import com.riskhan.desk_pilot_b.auth.service.AuthService;
import com.riskhan.desk_pilot_b.common.security.CurrentUser;
import com.riskhan.desk_pilot_b.user.dto.UserResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/company-signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse signUpCompany(@Valid @RequestBody CompanySignUpRequest request) {
        return authService.signUpCompany(request);
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal CurrentUser currentUser) {
        return authService.getProfile(currentUser);
    }
}
