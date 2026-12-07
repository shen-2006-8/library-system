package com.imeic.library.service;

import com.imeic.library.dto.LoginRequest;
import com.imeic.library.dto.LoginResponse;
import com.imeic.library.dto.RegisterRequest;
import com.imeic.library.entity.User;

public interface AuthService {
    LoginResponse login(LoginRequest request);
    User getCurrentUser(String username);
    User register(RegisterRequest request);
}
