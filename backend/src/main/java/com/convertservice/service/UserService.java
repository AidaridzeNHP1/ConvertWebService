package com.convertservice.service;

import com.convertservice.dto.auth.LoginRequest;
import com.convertservice.dto.auth.LoginResponse;
import com.convertservice.dto.user.UpdateProfileRequest;
import com.convertservice.dto.user.UserProfileResponse;
import com.convertservice.dto.user.UserRegistrationRequest;
import com.convertservice.model.User;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface UserService extends UserDetailsService {
    User registerUser(UserRegistrationRequest request);
    LoginResponse login(LoginRequest request);
    User getCurrentUser();
    UserProfileResponse getCurrentUserProfile();
    UserProfileResponse updateCurrentUserProfile(UpdateProfileRequest request);
    User getUserById(Long id);
    User getUserByUsername(String username);
    User getUserByEmail(String email);
    void updateUser(User user);
    void deleteUser(Long id);
} 
