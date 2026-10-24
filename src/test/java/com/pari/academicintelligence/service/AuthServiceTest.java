package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.JwtResponse;
import com.pari.academicintelligence.dto.LoginRequest;
import com.pari.academicintelligence.dto.RegisterRequest;
import com.pari.academicintelligence.entity.Role;
import com.pari.academicintelligence.entity.User;
import com.pari.academicintelligence.exception.UserAlreadyExistsException;
import com.pari.academicintelligence.repository.StudentRepository;
import com.pari.academicintelligence.repository.UserRepository;
import com.pari.academicintelligence.security.CustomUserDetails;
import com.pari.academicintelligence.security.JwtTokenProvider;
import com.pari.academicintelligence.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentRepository studentRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuthenticationManager authenticationManager;

    @Mock
    private JwtTokenProvider tokenProvider;

    @InjectMocks
    private AuthServiceImpl authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User sampleUser;
    private Authentication authentication;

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

        sampleUser = User.builder()
                .id(1L)
                .username("john_student")
                .email("john@university.edu")
                .password("encoded_password")
                .role(Role.STUDENT)
                .build();

        CustomUserDetails userDetails = CustomUserDetails.build(sampleUser);
        authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    }

    @Test
    void register_Success_AlwaysAssignsStudentRoleAndEncodesPassword() {
        when(userRepository.existsByUsername("john_student")).thenReturn(false);
        when(userRepository.existsByEmail("john@university.edu")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded_password");
        when(userRepository.save(any(User.class))).thenReturn(sampleUser);
        when(studentRepository.findByStudentId("john_student")).thenReturn(Optional.empty());
        when(studentRepository.findByEmail("john@university.edu")).thenReturn(Optional.empty());
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(tokenProvider.generateToken(any())).thenReturn("sample.jwt.token");

        JwtResponse response = authService.register(registerRequest);

        assertNotNull(response);
        assertEquals("sample.jwt.token", response.getToken());
        assertEquals("john_student", response.getUsername());

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User savedUser = userCaptor.getValue();

        assertEquals(Role.STUDENT, savedUser.getRole());
        assertEquals("encoded_password", savedUser.getPassword());
        verify(passwordEncoder, times(1)).encode("password123");
    }

    @Test
    void register_DuplicateUsername_ThrowsUserAlreadyExistsException() {
        when(userRepository.existsByUsername("john_student")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class, () -> authService.register(registerRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void register_DuplicateEmail_ThrowsUserAlreadyExistsException() {
        when(userRepository.existsByUsername("john_student")).thenReturn(false);
        when(userRepository.existsByEmail("john@university.edu")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class, () -> authService.register(registerRequest));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_Success_ReturnsJwtToken() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(tokenProvider.generateToken(any())).thenReturn("sample.jwt.token");
        when(studentRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(studentRepository.findByStudentId("john_student")).thenReturn(Optional.empty());
        when(studentRepository.findByEmail("john@university.edu")).thenReturn(Optional.empty());

        JwtResponse response = authService.login(loginRequest);

        assertNotNull(response);
        assertEquals("sample.jwt.token", response.getToken());
        assertEquals("john_student", response.getUsername());
    }
}
