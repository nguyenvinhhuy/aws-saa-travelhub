package com.travelhub.backend.user.service;

import com.travelhub.backend.user.dto.request.LoginRequest;
import com.travelhub.backend.user.dto.request.RefreshRequest;
import com.travelhub.backend.user.dto.request.RegisterRequest;
import com.travelhub.backend.user.dto.response.AuthResponse;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshRequest request);

    void logout(RefreshRequest request);
}
