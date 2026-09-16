package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.JwtResponse;
import com.pari.academicintelligence.dto.LoginRequest;
import com.pari.academicintelligence.dto.RegisterRequest;

public interface AuthService {
    JwtResponse register(RegisterRequest request);
    JwtResponse login(LoginRequest request);
}
