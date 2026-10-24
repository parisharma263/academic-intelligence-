package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.JwtResponse;
import com.pari.academicintelligence.dto.LoginRequest;
import com.pari.academicintelligence.dto.RegisterRequest;
import com.pari.academicintelligence.entity.Role;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.entity.User;
import com.pari.academicintelligence.exception.UserAlreadyExistsException;
import com.pari.academicintelligence.repository.StudentRepository;
import com.pari.academicintelligence.repository.UserRepository;
import com.pari.academicintelligence.security.CustomUserDetails;
import com.pari.academicintelligence.security.JwtTokenProvider;
import com.pari.academicintelligence.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;

    @Override
    public JwtResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new UserAlreadyExistsException("Username '" + request.getUsername() + "' is already taken.");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new UserAlreadyExistsException("Email '" + request.getEmail() + "' is already in use.");
        }

        // Public registration always assigns Role.STUDENT
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.STUDENT)
                .build();

        User savedUser = userRepository.save(user);

        // Auto-link or auto-provision Student entity for this student user
        String studentBizId = request.getUsername();
        String studentName = request.getUsername();
        Optional<Student> existingStudent = studentRepository.findByStudentId(studentBizId)
                .or(() -> studentRepository.findByEmail(request.getEmail()));

        Student student;
        if (existingStudent.isPresent()) {
            student = existingStudent.get();
            student.setUser(savedUser);
            studentRepository.save(student);
            studentBizId = student.getStudentId();
            studentName = student.getName();
        } else {
            student = Student.builder()
                    .studentId(studentBizId)
                    .name(studentName)
                    .email(request.getEmail())
                    .department("Computer Science and Engineering")
                    .semester(1)
                    .currentCgpa(7.5)
                    .user(savedUser)
                    .build();
            studentRepository.save(student);
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);

        String jwt = tokenProvider.generateToken(authentication);

        return JwtResponse.builder()
                .token(jwt)
                .type("Bearer")
                .id(savedUser.getId())
                .username(savedUser.getUsername())
                .email(savedUser.getEmail())
                .role(savedUser.getRole())
                .studentId(studentBizId)
                .name(studentName)
                .build();
    }

    @Override
    public JwtResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword())
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = tokenProvider.generateToken(authentication);

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        String studentBizId = null;
        String fullName = userDetails.getUsername();

        Optional<Student> studentOpt = studentRepository.findByUserId(userDetails.getId())
                .or(() -> studentRepository.findByStudentId(userDetails.getUsername()))
                .or(() -> studentRepository.findByEmail(userDetails.getEmail()));

        if (studentOpt.isPresent()) {
            studentBizId = studentOpt.get().getStudentId();
            fullName = studentOpt.get().getName();
        }

        return JwtResponse.builder()
                .token(jwt)
                .type("Bearer")
                .id(userDetails.getId())
                .username(userDetails.getUsername())
                .email(userDetails.getEmail())
                .role(userDetails.getRole())
                .studentId(studentBizId)
                .name(fullName)
                .build();
    }
}
