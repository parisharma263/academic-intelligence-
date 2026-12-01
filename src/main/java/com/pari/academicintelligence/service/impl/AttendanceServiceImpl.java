package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.AttendanceRequest;
import com.pari.academicintelligence.dto.AttendanceResponse;
import com.pari.academicintelligence.entity.Attendance;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.repository.AttendanceRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final StudentAccessValidator accessValidator;

    @Override
    @Transactional
    public AttendanceResponse addAttendance(String studentIdentifier, AttendanceRequest request) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);

        Attendance attendance = Attendance.builder()
                .student(student)
                .subjectCode(request.getSubjectCode())
                .subjectName(request.getSubjectName())
                .semester(request.getSemester())
                .attendancePercentage(request.getAttendancePercentage())
                .build();

        Attendance savedAttendance = attendanceRepository.save(attendance);
        return mapToResponse(savedAttendance);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AttendanceResponse> getAttendance(String studentIdentifier) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);
        List<Attendance> records = attendanceRepository.findByStudentId(student.getId());
        return records.stream()
                .sorted(Comparator.comparing(Attendance::getId, Comparator.nullsLast(Long::compareTo)))
                .map(this::mapToResponse)
                .toList();
    }

    private AttendanceResponse mapToResponse(Attendance attendance) {
        return AttendanceResponse.builder()
                .id(attendance.getId())
                .studentId(attendance.getStudent().getStudentId())
                .subjectCode(attendance.getSubjectCode())
                .subjectName(attendance.getSubjectName())
                .semester(attendance.getSemester())
                .attendancePercentage(attendance.getAttendancePercentage())
                .build();
    }
}
