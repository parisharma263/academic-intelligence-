package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.JwtResponse;
import com.pari.academicintelligence.dto.LoginRequest;
import com.pari.academicintelligence.dto.RegisterRequest;
import com.pari.academicintelligence.entity.Role;
import com.pari.academicintelligence.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @InjectMocks
    private AuthController authController;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private JwtResponse jwtResponse;

    @BeforeEach
    void setUp() {
        registerRequest = RegisterRequest.builder()
                .username("john_student")
                .email("john@university.edu")
                .password("password123")
                .build();

        loginRequest = LoginRequest.builder()
                .username("john_student")
                .password("password123")
                .build();

        jwtResponse = JwtResponse.builder()
                .token("jwt.token.here")
                .type("Bearer")
                .id(1L)
                .username("john_student")
                .email("john@university.edu")
                .role(Role.STUDENT)
                .build();
    }

    @Test
    void registerUser_Returns201Created() {
        when(authService.register(any(RegisterRequest.class))).thenReturn(jwtResponse);

        ResponseEntity<JwtResponse> responseEntity = authController.registerUser(registerRequest);

        assertEquals(HttpStatus.CREATED, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals("jwt.token.here", responseEntity.getBody().getToken());
    }

    @Test
    void authenticateUser_Returns200OK() {
        when(authService.login(any(LoginRequest.class))).thenReturn(jwtResponse);

        ResponseEntity<JwtResponse> responseEntity = authController.authenticateUser(loginRequest);

        assertEquals(HttpStatus.OK, responseEntity.getStatusCode());
        assertNotNull(responseEntity.getBody());
        assertEquals("jwt.token.here", responseEntity.getBody().getToken());
    }
}
