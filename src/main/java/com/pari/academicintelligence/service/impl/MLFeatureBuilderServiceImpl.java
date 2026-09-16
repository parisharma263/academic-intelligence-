package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.entity.AcademicRecord;
import com.pari.academicintelligence.entity.Attendance;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.entity.SubjectMark;
import com.pari.academicintelligence.exception.InsufficientAcademicDataException;
import com.pari.academicintelligence.repository.AcademicRecordRepository;
import com.pari.academicintelligence.repository.AttendanceRepository;
import com.pari.academicintelligence.repository.BacklogRepository;
import com.pari.academicintelligence.repository.SubjectMarkRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.MLFeatureBuilderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class MLFeatureBuilderServiceImpl implements MLFeatureBuilderService {

    private final StudentAccessValidator studentAccessValidator;
    private final AcademicRecordRepository academicRecordRepository;
    private final AttendanceRepository attendanceRepository;
    private final BacklogRepository backlogRepository;
    private final SubjectMarkRepository subjectMarkRepository;

    @Override
    @Transactional(readOnly = true)
    public MLPredictionRequest buildFeatures(String studentIdentifier) {
        Student student = studentAccessValidator.findStudentByIdentifier(studentIdentifier);

        if (student.getCurrentCgpa() == null || student.getSemester() == null) {
            throw new InsufficientAcademicDataException(
                    "Student is missing current CGPA or semester required for prediction");
        }

        Double attendancePercentage = averageAttendance(student.getId());
        Integer backlogCount = backlogRepository.findByStudentId(student.getId()).size();
        AcademicRecord latestRecord = resolveLatestAcademicRecord(student.getId());
        Double averageSubjectMarks = averageSubjectMarks(student.getId());

        return MLPredictionRequest.builder()
                .studentId(student.getStudentId())
                .currentCgpa(student.getCurrentCgpa())
                .attendancePercentage(attendancePercentage)
                .backlogCount(backlogCount)
                .semester(student.getSemester())
                .totalCredits(latestRecord.getTotalCredits())
                .earnedCredits(latestRecord.getEarnedCredits())
                .averageSubjectMarks(averageSubjectMarks)
                .build();
    }

    private Double averageAttendance(Long studentPk) {
        List<Attendance> attendanceRecords = attendanceRepository.findByStudentId(studentPk);
        List<Double> percentages = attendanceRecords.stream()
                .map(Attendance::getAttendancePercentage)
                .filter(Objects::nonNull)
                .toList();

        if (percentages.isEmpty()) {
            throw new InsufficientAcademicDataException(
                    "No attendance data available for student; cannot compute attendance percentage");
        }

        return percentages.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElseThrow(() -> new InsufficientAcademicDataException(
                        "No attendance data available for student; cannot compute attendance percentage"));
    }

    private AcademicRecord resolveLatestAcademicRecord(Long studentPk) {
        List<AcademicRecord> records = academicRecordRepository.findByStudentId(studentPk);
        if (records.isEmpty()) {
            throw new InsufficientAcademicDataException(
                    "No academic records available for student; cannot determine credits");
        }

        AcademicRecord latest = records.stream()
                .max(Comparator
                        .comparing(AcademicRecord::getSemester, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(AcademicRecord::getId, Comparator.nullsLast(Long::compareTo)))
                .orElseThrow(() -> new InsufficientAcademicDataException(
                        "No academic records available for student; cannot determine credits"));

        if (latest.getTotalCredits() == null || latest.getEarnedCredits() == null) {
            throw new InsufficientAcademicDataException(
                    "Latest academic record is missing total or earned credits");
        }

        return latest;
    }

    private Double averageSubjectMarks(Long studentPk) {
        List<SubjectMark> marks = subjectMarkRepository.findByStudentId(studentPk);
        List<Double> values = marks.stream()
                .map(SubjectMark::getMarks)
                .filter(Objects::nonNull)
                .toList();

        if (values.isEmpty()) {
            throw new InsufficientAcademicDataException(
                    "No subject marks available for student; cannot compute average subject marks");
        }

        return values.stream()
                .mapToDouble(Double::doubleValue)
                .average()
                .orElseThrow(() -> new InsufficientAcademicDataException(
                        "No subject marks available for student; cannot compute average subject marks"));
    }
}
