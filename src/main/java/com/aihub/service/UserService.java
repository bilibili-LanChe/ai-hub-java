package com.aihub.service;

import com.aihub.dto.request.LoginRequest;
import com.aihub.dto.request.RegisterRequest;
import com.aihub.dto.response.LoginResponse;
import com.aihub.dto.response.UserProfileResponse;

public interface UserService {
    void register(RegisterRequest request);
    LoginResponse login(LoginRequest request);
    UserProfileResponse getProfile(Long userId);
}
