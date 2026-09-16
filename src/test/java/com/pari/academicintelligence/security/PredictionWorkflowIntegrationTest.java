package com.pari.academicintelligence.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.entity.*;
import com.pari.academicintelligence.repository.*;
import com.pari.academicintelligence.service.MLClientService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class PredictionWorkflowIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private AcademicRecordRepository academicRecordRepository;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private SubjectMarkRepository subjectMarkRepository;

    @Autowired
    private BacklogRepository backlogRepository;

    @Autowired
    private PredictionHistoryRepository predictionHistoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private MLClientService mlClientService;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    private MockMvc mockMvc;
    private String studentToken;
    private String otherStudentToken;
    private String facultyToken;
    private String adminToken;

    private Student student1;
    private Student student2;

    private MLPredictionResponse sampleResponse;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        User studentUser1 = userRepository.save(User.builder()
                .username("predstudent1")
                .email("predstudent1@university.edu")
                .password(passwordEncoder.encode("Password@123"))
                .role(Role.STUDENT)
                .build());

        student1 = studentRepository.save(Student.builder()
                .studentId("STU2001")
                .name("Alice Pred")
                .email("predstudent1@university.edu")
                .department("CS")
                .semester(5)
                .currentCgpa(8.5)
                .user(studentUser1)
                .build());

        User studentUser2 = userRepository.save(User.builder()
                .username("predstudent2")
                .email("predstudent2@university.edu")
                .password(passwordEncoder.encode("Password@123"))
                .role(Role.STUDENT)
                .build());

        student2 = studentRepository.save(Student.builder()
                .studentId("STU2002")
                .name("Bob Pred")
                .email("predstudent2@university.edu")
                .department("EC")
                .semester(4)
                .currentCgpa(7.0)
                .user(studentUser2)
                .build());

        User facultyUser = userRepository.save(User.builder()
                .username("predfaculty")
                .email("predfaculty@university.edu")
                .password(passwordEncoder.encode("Password@123"))
                .role(Role.FACULTY)
                .build());

        User adminUser = userRepository.save(User.builder()
                .username("predadmin")
                .email("predadmin@university.edu")
                .password(passwordEncoder.encode("Password@123"))
                .role(Role.ADMIN)
                .build());

        seedAcademicData(student1);
        seedAcademicData(student2);

        studentToken = jwtTokenProvider.generateTokenFromUsernameAndRole(studentUser1.getUsername(), "STUDENT");
        otherStudentToken = jwtTokenProvider.generateTokenFromUsernameAndRole(studentUser2.getUsername(), "STUDENT");
        facultyToken = jwtTokenProvider.generateTokenFromUsernameAndRole(facultyUser.getUsername(), "FACULTY");
        adminToken = jwtTokenProvider.generateTokenFromUsernameAndRole(adminUser.getUsername(), "ADMIN");

        sampleResponse = MLPredictionResponse.builder()
                .studentId("STU2001")
                .dropoutRisk(0.08)
                .placementProbability(0.91)
                .riskLevel("LOW")
                .recommendation("Maintain performance")
                .build();
    }

    private void seedAcademicData(Student student) {
        academicRecordRepository.save(AcademicRecord.builder()
                .student(student)
                .semester(student.getSemester())
                .sgpa(8.0)
                .totalCredits(24)
                .earnedCredits(22)
                .build());
        attendanceRepository.save(Attendance.builder()
                .student(student)
                .subjectCode("CS301")
                .subjectName("Algorithms")
                .semester(student.getSemester())
                .attendancePercentage(90.0)
                .build());
        subjectMarkRepository.save(SubjectMark.builder()
                .student(student)
                .subjectCode("CS301")
                .subjectName("Algorithms")
                .semester(student.getSemester())
                .marks(85.0)
                .grade("A")
                .build());
        backlogRepository.save(Backlog.builder()
                .student(student)
                .subjectCode("CS201")
                .subjectName("Old Subject")
                .semester(2)
                .status("PENDING")
                .build());
    }

    @Test
    void getPrediction_Unauthenticated_Returns401() throws Exception {
        mockMvc.perform(get("/api/predictions/STU2001"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getPrediction_StudentOwn_Returns200() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/predictions/STU2001")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value("STU2001"))
                .andExpect(jsonPath("$.riskLevel").value("LOW"));
    }

    @Test
    void getPrediction_StudentOther_Returns403() throws Exception {
        mockMvc.perform(get("/api/predictions/STU2002")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getPrediction_FacultyAny_Returns200() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/predictions/STU2001")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").value("LOW"));
    }

    @Test
    void getPrediction_AdminAny_Returns200() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/predictions/STU2002")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void getPrediction_MissingStudent_Returns404() throws Exception {
        mockMvc.perform(get("/api/predictions/MISSING999")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getPrediction_MlFailure_Returns502() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class)))
                .thenThrow(new com.pari.academicintelligence.exception.MLServiceException("down"));

        mockMvc.perform(get("/api/predictions/STU2001")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502));
    }

    @Test
    void getPrediction_Success_CreatesHistory() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class))).thenReturn(sampleResponse);

        mockMvc.perform(get("/api/predictions/STU2001")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/predictions/STU2001/history")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].studentId").value("STU2001"))
                .andExpect(jsonPath("$[0].riskLevel").value("LOW"))
                .andExpect(jsonPath("$[0].createdAt").exists());
    }

    @Test
    void getHistory_StudentOwn_Returns200() throws Exception {
        predictionHistoryRepository.save(PredictionHistory.builder()
                .student(student1)
                .dropoutRisk(0.1)
                .placementProbability(0.9)
                .riskLevel("LOW")
                .recommendation("Ok")
                .createdAt(LocalDateTime.of(2026, 1, 1, 10, 0))
                .build());

        mockMvc.perform(get("/api/predictions/STU2001/history")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].recommendation").value("Ok"));
    }

    @Test
    void getHistory_StudentOther_Returns403() throws Exception {
        mockMvc.perform(get("/api/predictions/STU2002/history")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getHistory_FacultyAny_Returns200() throws Exception {
        mockMvc.perform(get("/api/predictions/STU2001/history")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getHistory_AdminAny_Returns200() throws Exception {
        mockMvc.perform(get("/api/predictions/STU2002/history")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void getHistory_MissingStudent_Returns404() throws Exception {
        mockMvc.perform(get("/api/predictions/MISSING999/history")
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void getHistory_ReturnsLatestFiveDescending() throws Exception {
        LocalDateTime base = LocalDateTime.of(2026, 1, 1, 10, 0);
        for (int i = 1; i <= 7; i++) {
            predictionHistoryRepository.save(PredictionHistory.builder()
                    .student(student1)
                    .dropoutRisk(0.01 * i)
                    .placementProbability(0.9)
                    .riskLevel("L" + i)
                    .recommendation("R" + i)
                    .createdAt(base.plusHours(i))
                    .build());
        }
        predictionHistoryRepository.flush();

        mockMvc.perform(get("/api/predictions/STU2001/history")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[0].riskLevel").value("L7"))
                .andExpect(jsonPath("$[1].riskLevel").value("L6"))
                .andExpect(jsonPath("$[2].riskLevel").value("L5"))
                .andExpect(jsonPath("$[3].riskLevel").value("L4"))
                .andExpect(jsonPath("$[4].riskLevel").value("L3"));
    }

    @Test
    void getHistory_Empty_ReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/predictions/STU2001/history")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void postPrediction_StillWorks_WithValidJwt() throws Exception {
        when(mlClientService.predict(any(MLPredictionRequest.class))).thenReturn(sampleResponse);

        MLPredictionRequest request = MLPredictionRequest.builder()
                .studentId("STU2001")
                .currentCgpa(8.5)
                .attendancePercentage(92.0)
                .backlogCount(0)
                .semester(5)
                .build();

        mockMvc.perform(post("/api/predictions")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.riskLevel").value("LOW"));
    }
}
