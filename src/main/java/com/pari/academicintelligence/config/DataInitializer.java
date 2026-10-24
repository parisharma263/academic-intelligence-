package com.pari.academicintelligence.config;

import com.pari.academicintelligence.entity.*;
import com.pari.academicintelligence.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final AttendanceRepository attendanceRepository;
    private final BacklogRepository backlogRepository;
    private final SkillCertificationRepository skillCertificationRepository;
    private final SubjectMarkRepository subjectMarkRepository;
    private final PredictionHistoryRepository predictionHistoryRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Database already contains user records. Skipping automatic sample data seeding.");
            return;
        }

        log.info("Seeding realistic sample data for University Academic Intelligence Platform...");

        // 1. Admin User
        User admin = userRepository.save(User.builder()
                .username("admin")
                .email("admin@chitkara.edu.in")
                .password(passwordEncoder.encode("admin123"))
                .role(Role.ADMIN)
                .build());

        // 2. Faculty User (Dr. Preeti Saini - Project Supervisor)
        User faculty = userRepository.save(User.builder()
                .username("faculty_preeti")
                .email("preeti.saini@chitkara.edu.in")
                .password(passwordEncoder.encode("faculty123"))
                .role(Role.FACULTY)
                .build());

        // 3. Students (Project Team & Cohort)
        createStudentWithFullRecords(
                "2310992285", "Seerat Kaur", "seerat.kaur@chitkara.edu.in", "student123",
                "Computer Science and Engineering", 5, 8.65, 88.5,
                new double[]{8.2, 8.4, 8.7, 8.8, 8.65},
                new String[][]{
                        {"CS301", "Design & Analysis of Algorithms", "84.0", "A", "92.0"},
                        {"CS302", "Database Management Systems", "88.0", "A+", "89.0"},
                        {"CS303", "Operating Systems", "76.0", "B+", "84.0"},
                        {"CS304", "Machine Learning Fundamentals", "91.0", "O", "90.0"},
                        {"CS305", "Computer Networks", "82.0", "A", "87.0"}
                },
                new String[][]{}, // zero backlogs
                new String[][]{
                        {"Cloud Computing", "AWS Certified Cloud Practitioner"},
                        {"Machine Learning", "Deep Learning Specialization"}
                },
                0.06, 0.89, "LOW",
                "Consistent high academic trajectory. Maintain current pace and target competitive campus placement drives."
        );

        createStudentWithFullRecords(
                "2310992253", "Pari Sharma", "pari.sharma@chitkara.edu.in", "student123",
                "Computer Science and Engineering", 5, 8.92, 92.0,
                new double[]{8.5, 8.7, 9.0, 9.1, 8.92},
                new String[][]{
                        {"CS301", "Design & Analysis of Algorithms", "92.0", "O", "95.0"},
                        {"CS302", "Database Management Systems", "89.0", "A+", "91.0"},
                        {"CS303", "Operating Systems", "85.0", "A", "90.0"},
                        {"CS304", "Machine Learning Fundamentals", "94.0", "O", "94.0"},
                        {"CS305", "Computer Networks", "88.0", "A+", "90.0"}
                },
                new String[][]{},
                new String[][]{
                        {"Full Stack Development", "Oracle Certified Java Professional"},
                        {"Data Science", "IBM Applied AI Professional"}
                },
                0.04, 0.94, "LOW",
                "Exceptional performance across theory and practical modules. Highly recommended for top tier product placement opportunities."
        );

        // At-Risk Student (Vivek Kumar - for Faculty Early-Warning Demonstration)
        createStudentWithFullRecords(
                "2310992323", "Vivek Kumar", "vivek.kumar@chitkara.edu.in", "student123",
                "Computer Science and Engineering", 5, 6.15, 66.5,
                new double[]{7.0, 6.8, 6.3, 6.0, 6.15},
                new String[][]{
                        {"CS301", "Design & Analysis of Algorithms", "52.0", "D", "68.0"},
                        {"CS302", "Database Management Systems", "61.0", "C", "72.0"},
                        {"CS303", "Operating Systems", "41.0", "F", "58.0"},
                        {"CS304", "Machine Learning Fundamentals", "55.0", "D", "70.0"},
                        {"CS305", "Computer Networks", "44.0", "F", "65.0"}
                },
                new String[][]{
                        {"CS303", "Operating Systems", "Active"},
                        {"CS305", "Computer Networks", "Active"}
                },
                new String[][]{
                        {"Web Basics", "Frontend Foundations Certificate"}
                },
                0.78, 0.32, "HIGH",
                "Urgent counseling required: Attendance dropped below 70% threshold and student holds 2 active backlogs in core courses. Schedule mentor session."
        );

        // Moderate-Risk Student (Tanisha Singhal)
        createStudentWithFullRecords(
                "2310992463", "Tanisha Singhal", "tanisha.singhal@chitkara.edu.in", "student123",
                "Computer Science and Engineering", 5, 7.20, 74.0,
                new double[]{7.5, 7.3, 7.1, 7.0, 7.20},
                new String[][]{
                        {"CS301", "Design & Analysis of Algorithms", "68.0", "B", "76.0"},
                        {"CS302", "Database Management Systems", "74.0", "B+", "78.0"},
                        {"CS303", "Operating Systems", "48.0", "E", "69.0"},
                        {"CS304", "Machine Learning Fundamentals", "77.0", "B+", "75.0"},
                        {"CS305", "Computer Networks", "64.0", "C", "72.0"}
                },
                new String[][]{
                        {"CS303", "Operating Systems", "Active"}
                },
                new String[][]{
                        {"Python Programming", "Python Institute PCAP"}
                },
                0.46, 0.62, "MODERATE",
                "Attendance in Operating Systems is 69%, slightly below the 75% university policy. Clear backlog in CS303 to boost placement eligibility."
        );

        // Additional Cohort Students for Rich Aggregations & Correlation Scatter
        createCohortStudent("2310992101", "Aarav Sharma", "aarav@chitkara.edu.in", "Computer Science and Engineering", 5, 8.10, 85.0, 0, 0.12, 0.82, "LOW");
        createCohortStudent("2310992102", "Diya Patel", "diya@chitkara.edu.in", "Computer Science and Engineering", 5, 7.80, 81.0, 0, 0.20, 0.74, "LOW");
        createCohortStudent("2310992103", "Rohan Mehta", "rohan@chitkara.edu.in", "Computer Science and Engineering", 5, 5.85, 62.0, 3, 0.85, 0.25, "HIGH");
        createCohortStudent("2310992104", "Ishaan Verma", "ishaan@chitkara.edu.in", "Electronics and Communication", 5, 7.40, 78.0, 1, 0.38, 0.68, "MODERATE");
        createCohortStudent("2310992105", "Ananya Reddy", "ananya@chitkara.edu.in", "Electronics and Communication", 5, 8.55, 90.0, 0, 0.08, 0.88, "LOW");
        createCohortStudent("2310992106", "Kabir Singh", "kabir@chitkara.edu.in", "Mechanical Engineering", 5, 6.20, 68.0, 2, 0.72, 0.35, "HIGH");
        createCohortStudent("2310992107", "Simran Kaur", "simran@chitkara.edu.in", "Computer Science and Engineering", 5, 8.80, 93.0, 0, 0.05, 0.91, "LOW");
        createCohortStudent("2310992108", "Manish Joshi", "manish@chitkara.edu.in", "Computer Science and Engineering", 5, 7.10, 73.0, 1, 0.44, 0.58, "MODERATE");

        log.info("Sample academic data seeding complete! System ready for demonstration.");
    }

    private void createStudentWithFullRecords(
            String studentId, String name, String email, String rawPassword,
            String department, int semester, double cgpa, double avgAttendance,
            double[] semesterSgpas,
            String[][] subjects,
            String[][] backlogs,
            String[][] certs,
            double dropoutRisk, double placementProb, String riskLevel, String recommendation
    ) {
        User user = userRepository.save(User.builder()
                .username(studentId)
                .email(email)
                .password(passwordEncoder.encode(rawPassword))
                .role(Role.STUDENT)
                .build());

        Student student = studentRepository.save(Student.builder()
                .studentId(studentId)
                .name(name)
                .email(email)
                .department(department)
                .semester(semester)
                .currentCgpa(cgpa)
                .user(user)
                .build());

        int totalCreditsAccum = 0;
        for (int i = 0; i < semesterSgpas.length; i++) {
            int sem = i + 1;
            totalCreditsAccum += 22;
            int earned = backlogs.length > 0 && sem == semester ? totalCreditsAccum - (backlogs.length * 4) : totalCreditsAccum;
            academicRecordRepository.save(AcademicRecord.builder()
                    .student(student)
                    .semester(sem)
                    .sgpa(semesterSgpas[i])
                    .totalCredits(totalCreditsAccum)
                    .earnedCredits(earned)
                    .build());
        }

        for (String[] sub : subjects) {
            subjectMarkRepository.save(SubjectMark.builder()
                    .student(student)
                    .subjectCode(sub[0])
                    .subjectName(sub[1])
                    .semester(semester)
                    .marks(Double.parseDouble(sub[2]))
                    .grade(sub[3])
                    .build());

            attendanceRepository.save(Attendance.builder()
                    .student(student)
                    .subjectCode(sub[0])
                    .subjectName(sub[1])
                    .semester(semester)
                    .attendancePercentage(Double.parseDouble(sub[4]))
                    .build());
        }

        for (String[] bl : backlogs) {
            backlogRepository.save(Backlog.builder()
                    .student(student)
                    .subjectCode(bl[0])
                    .subjectName(bl[1])
                    .semester(semester)
                    .status(bl[2])
                    .build());
        }

        for (String[] cert : certs) {
            skillCertificationRepository.save(SkillCertification.builder()
                    .student(student)
                    .skillName(cert[0])
                    .certificationName(cert[1])
                    .certificationDate(LocalDate.now().minusMonths(3))
                    .build());
        }

        predictionHistoryRepository.save(PredictionHistory.builder()
                .student(student)
                .dropoutRisk(dropoutRisk)
                .placementProbability(placementProb)
                .riskLevel(riskLevel)
                .recommendation(recommendation)
                .createdAt(LocalDateTime.now())
                .build());
    }

    private void createCohortStudent(
            String studentId, String name, String email, String department,
            int semester, double cgpa, double attendancePct, int backlogCount,
            double dropoutRisk, double placementProb, String riskLevel
    ) {
        User user = userRepository.save(User.builder()
                .username(studentId)
                .email(email)
                .password(passwordEncoder.encode("student123"))
                .role(Role.STUDENT)
                .build());

        Student student = studentRepository.save(Student.builder()
                .studentId(studentId)
                .name(name)
                .email(email)
                .department(department)
                .semester(semester)
                .currentCgpa(cgpa)
                .user(user)
                .build());

        academicRecordRepository.save(AcademicRecord.builder()
                .student(student)
                .semester(semester)
                .sgpa(cgpa)
                .totalCredits(semester * 22)
                .earnedCredits((semester * 22) - (backlogCount * 4))
                .build());

        subjectMarkRepository.save(SubjectMark.builder()
                .student(student)
                .subjectCode("CORE501")
                .subjectName("Core Engineering Module")
                .semester(semester)
                .marks(Math.min(100.0, Math.max(35.0, cgpa * 9.5)))
                .grade(cgpa >= 8.5 ? "A+" : cgpa >= 7.0 ? "A" : cgpa >= 6.0 ? "B" : "C")
                .build());

        attendanceRepository.save(Attendance.builder()
                .student(student)
                .subjectCode("CORE501")
                .subjectName("Core Engineering Module")
                .semester(semester)
                .attendancePercentage(attendancePct)
                .build());

        if (backlogCount > 0) {
            for (int i = 1; i <= backlogCount; i++) {
                backlogRepository.save(Backlog.builder()
                        .student(student)
                        .subjectCode("FAIL" + i)
                        .subjectName("Elective Course " + i)
                        .semester(semester)
                        .status("Active")
                        .build());
            }
        }

        predictionHistoryRepository.save(PredictionHistory.builder()
                .student(student)
                .dropoutRisk(dropoutRisk)
                .placementProbability(placementProb)
                .riskLevel(riskLevel)
                .recommendation("Academic advisory profile generated for cohort analytics.")
                .createdAt(LocalDateTime.now())
                .build());
    }
}
