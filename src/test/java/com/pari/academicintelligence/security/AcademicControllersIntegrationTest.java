package com.pari.academicintelligence.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pari.academicintelligence.dto.*;
import com.pari.academicintelligence.entity.Role;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.entity.User;
import com.pari.academicintelligence.repository.StudentRepository;
import com.pari.academicintelligence.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@Transactional
class AcademicControllersIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    private MockMvc mockMvc;
    private String studentToken;
    private String facultyToken;
    private String otherStudentToken;

    private Student student1;
    private Student student2;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();

        User studentUser1 = userRepository.save(User.builder()
                .username("student1")
                .email("student1@university.edu")
                .password(passwordEncoder.encode("Password@123"))
                .role(Role.STUDENT)
                .build());

        student1 = studentRepository.save(Student.builder()
                .studentId("STU1001")
                .name("Alice")
                .email("student1@university.edu")
                .department("CS")
                .semester(4)
                .currentCgpa(8.5)
                .user(studentUser1)
                .build());

        User studentUser2 = userRepository.save(User.builder()
                .username("student2")
                .email("student2@university.edu")
                .password(passwordEncoder.encode("Password@123"))
                .role(Role.STUDENT)
                .build());

        student2 = studentRepository.save(Student.builder()
                .studentId("STU1002")
                .name("Bob")
                .email("student2@university.edu")
                .department("EC")
                .semester(4)
                .currentCgpa(7.5)
                .user(studentUser2)
                .build());

        User facultyUser = userRepository.save(User.builder()
                .username("faculty1")
                .email("faculty1@university.edu")
                .password(passwordEncoder.encode("Password@123"))
                .role(Role.FACULTY)
                .build());

        studentToken = jwtTokenProvider.generateTokenFromUsernameAndRole(studentUser1.getUsername(), "STUDENT");
        otherStudentToken = jwtTokenProvider.generateTokenFromUsernameAndRole(studentUser2.getUsername(), "STUDENT");
        facultyToken = jwtTokenProvider.generateTokenFromUsernameAndRole(facultyUser.getUsername(), "FACULTY");
    }

    @Test
    void unauthenticatedRequest_Returns401() throws Exception {
        mockMvc.perform(get("/api/academics/STU1001"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void addAndGetAcademicRecord_Success() throws Exception {
        AcademicRecordRequest request = AcademicRecordRequest.builder()
                .semester(4)
                .sgpa(8.9)
                .totalCredits(22)
                .earnedCredits(22)
                .build();

        mockMvc.perform(post("/api/academics/STU1001")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentId").value("STU1001"))
                .andExpect(jsonPath("$.sgpa").value(8.9));

        mockMvc.perform(get("/api/academics/STU1001")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sgpa").value(8.9));
    }

    @Test
    void studentAccessingOtherStudentData_Returns403() throws Exception {
        mockMvc.perform(get("/api/academics/STU1002")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void facultyAccessingAnyStudentData_Success() throws Exception {
        AcademicRecordRequest request = AcademicRecordRequest.builder()
                .semester(4)
                .sgpa(9.0)
                .totalCredits(20)
                .earnedCredits(20)
                .build();

        mockMvc.perform(post("/api/academics/STU1001")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());
    }

    @Test
    void nonExistentStudent_Returns404() throws Exception {
        AcademicRecordRequest request = AcademicRecordRequest.builder()
                .semester(4)
                .sgpa(8.9)
                .totalCredits(22)
                .earnedCredits(22)
                .build();

        mockMvc.perform(post("/api/academics/STU9999")
                        .header("Authorization", "Bearer " + facultyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidAcademicRecordRequest_Returns400() throws Exception {
        AcademicRecordRequest invalidRequest = AcademicRecordRequest.builder()
                .semester(15) // Invalid semester > 12
                .sgpa(15.0) // Invalid SGPA > 10.0
                .totalCredits(-5) // Negative credits
                .earnedCredits(20)
                .build();

        mockMvc.perform(post("/api/academics/STU1001")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void addAndGetSubjectMark_Success() throws Exception {
        SubjectMarkRequest request = SubjectMarkRequest.builder()
                .subjectCode("CS201")
                .subjectName("Algorithms")
                .semester(4)
                .marks(92.0)
                .grade("O")
                .build();

        mockMvc.perform(post("/api/academics/STU1001/subject-marks")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.subjectCode").value("CS201"))
                .andExpect(jsonPath("$.grade").value("O"));

        mockMvc.perform(get("/api/academics/STU1001/subject-marks")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectCode").value("CS201"));
    }

    @Test
    void addAndGetAttendance_Success() throws Exception {
        AttendanceRequest request = AttendanceRequest.builder()
                .subjectCode("CS201")
                .subjectName("Algorithms")
                .semester(4)
                .attendancePercentage(95.0)
                .build();

        mockMvc.perform(post("/api/attendance/STU1001")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.attendancePercentage").value(95.0));

        mockMvc.perform(get("/api/attendance/STU1001")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].attendancePercentage").value(95.0));
    }

    @Test
    void addAndGetBacklogs_Success() throws Exception {
        BacklogRequest request = BacklogRequest.builder()
                .subjectCode("MA101")
                .subjectName("Mathematics I")
                .semester(1)
                .status("CLEARED")
                .build();

        mockMvc.perform(post("/api/backlogs/STU1001")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CLEARED"));

        mockMvc.perform(get("/api/backlogs/STU1001")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].subjectCode").value("MA101"));
    }

    @Test
    void addAndGetSkills_Success() throws Exception {
        String jsonContent = "{\"skillName\":\"Python\",\"certificationName\":\"Python for Data Science\",\"certificationDate\":\"2025-06-15\"}";

        mockMvc.perform(post("/api/skills/STU1001")
                        .header("Authorization", "Bearer " + studentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonContent))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.skillName").value("Python"));

        mockMvc.perform(get("/api/skills/STU1001")
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].skillName").value("Python"));
    }

    @Test
    void csvUpload_FacultyRole_Success() throws Exception {
        String csvData = "studentId,semester,sgpa,totalCredits,earnedCredits\n" +
                "STU1001,4,8.9,22,22\n" +
                "STU1002,4,7.8,22,22\n";

        MockMultipartFile file = new MockMultipartFile(
                "file", "academics.csv", "text/csv", csvData.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/academics/upload-csv")
                        .file(file)
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRows").value(2))
                .andExpect(jsonPath("$.successfulRows").value(2))
                .andExpect(jsonPath("$.failedRows").value(0));
    }

    @Test
    void csvUpload_StudentRole_Returns403() throws Exception {
        String csvData = "studentId,semester,sgpa,totalCredits,earnedCredits\nSTU1001,4,8.9,22,22\n";
        MockMultipartFile file = new MockMultipartFile(
                "file", "academics.csv", "text/csv", csvData.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/academics/upload-csv")
                        .file(file)
                        .header("Authorization", "Bearer " + studentToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void csvUpload_InvalidFile_Returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "empty.csv", "text/csv", new byte[0]);

        mockMvc.perform(multipart("/api/academics/upload-csv")
                        .file(file)
                        .header("Authorization", "Bearer " + facultyToken))
                .andExpect(status().isBadRequest());
    }
}
