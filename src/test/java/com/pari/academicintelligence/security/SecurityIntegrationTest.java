package com.pari.academicintelligence.security;

import com.pari.academicintelligence.entity.Role;
import com.pari.academicintelligence.entity.User;
import com.pari.academicintelligence.repository.UserRepository;
import com.pari.academicintelligence.service.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Collections;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class SecurityIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private UserRepository userRepository;

    @MockitoBean
    private StudentService studentService;

    @BeforeEach
    void setup() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        userRepository.deleteAll();
        userRepository.save(User.builder()
                .username("teststudent")
                .email("teststudent@example.com")
                .password("password")
                .role(Role.STUDENT)
                .build());
    }

    @Test
    void protectedEndpoint_WithoutJwt_Returns401Unauthorized() throws Exception {
        mockMvc.perform(get("/api/students"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Unauthorized: Full authentication is required to access this resource"));
    }

    @Test
    void protectedEndpoint_WithValidJwt_Returns200OK() throws Exception {
        when(studentService.getAllStudents()).thenReturn(Collections.emptyList());

        String validToken = jwtTokenProvider.generateTokenFromUsernameAndRole("teststudent", "STUDENT");

        mockMvc.perform(get("/api/students")
                        .header("Authorization", "Bearer " + validToken))
                .andExpect(status().isOk());
    }

    @Test
    void adminEndpoint_WithStudentRole_Returns403Forbidden() throws Exception {
        String studentToken = jwtTokenProvider.generateTokenFromUsernameAndRole("teststudent", "STUDENT");

        mockMvc.perform(get("/api/admin/demo")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Access Denied: You do not have permission to access this resource"));
    }

    @Test
    void protectedEndpoint_WithInvalidJwt_Returns401Unauthorized() throws Exception {
        mockMvc.perform(get("/api/students")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpoint_WithValidJwtForNonExistentUser_Returns401Unauthorized() throws Exception {
        String tokenForNonExistentUser = jwtTokenProvider.generateTokenFromUsernameAndRole("nonexistentuser", "STUDENT");

        mockMvc.perform(get("/api/students")
                        .header("Authorization", "Bearer " + tokenForNonExistentUser))
                .andExpect(status().isUnauthorized());
    }
}
