package com.fintech.event_analytics_engine.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.fintech.event_analytics_engine.dto.ApiResponse;
import com.fintech.event_analytics_engine.dto.AuthResponse;
import com.fintech.event_analytics_engine.dto.LoginRequest;
import com.fintech.event_analytics_engine.dto.RegisterRequest;
import com.fintech.event_analytics_engine.service.AuthService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return new ResponseEntity<>(
                new ApiResponse<>(201, "User registered successfully", response),
                HttpStatus.CREATED
        );
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(
                new ApiResponse<>(200, "User authenticated successfully", response)
        );
    }
}
