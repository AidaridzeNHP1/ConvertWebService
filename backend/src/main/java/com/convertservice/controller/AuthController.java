package com.convertservice.controller;

import com.convertservice.dto.auth.LoginRequest;
import com.convertservice.dto.auth.LoginResponse;
import com.convertservice.dto.user.UpdateProfileRequest;
import com.convertservice.dto.user.UserProfileResponse;
import com.convertservice.dto.user.UserRegistrationRequest;
import com.convertservice.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }

    @PostMapping("/register")
    public ResponseEntity<LoginResponse> register(@Valid @RequestBody UserRegistrationRequest request) {
        userService.registerUser(request);
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername(request.getUsername() == null || request.getUsername().isBlank()
                ? request.getEmail()
                : request.getUsername());
        loginRequest.setPassword(request.getPassword());
        return ResponseEntity.ok(userService.login(loginRequest));
    }

    @GetMapping({"/profile", "/me"})
    public ResponseEntity<UserProfileResponse> getProfile() {
        return ResponseEntity.ok(userService.getCurrentUserProfile());
    }

    @PutMapping("/profile")
    public ResponseEntity<UserProfileResponse> updateProfile(@Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateCurrentUserProfile(request));
    }
} 
