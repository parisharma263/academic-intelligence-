package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.SubjectMarkRequest;
import com.pari.academicintelligence.dto.SubjectMarkResponse;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.entity.SubjectMark;
import com.pari.academicintelligence.repository.SubjectMarkRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.SubjectMarkService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubjectMarkServiceImpl implements SubjectMarkService {

    private final SubjectMarkRepository subjectMarkRepository;
    private final StudentAccessValidator accessValidator;

    @Override
    @Transactional
    public SubjectMarkResponse addSubjectMark(String studentIdentifier, SubjectMarkRequest request) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);

        SubjectMark subjectMark = SubjectMark.builder()
                .student(student)
                .subjectCode(request.getSubjectCode())
                .subjectName(request.getSubjectName())
                .semester(request.getSemester())
                .marks(request.getMarks())
                .grade(request.getGrade())
                .build();

        SubjectMark savedMark = subjectMarkRepository.save(subjectMark);
        return mapToResponse(savedMark);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SubjectMarkResponse> getSubjectMarks(String studentIdentifier) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);
        List<SubjectMark> marks = subjectMarkRepository.findByStudentId(student.getId());
        return marks.stream()
                .sorted(Comparator.comparing(SubjectMark::getId, Comparator.nullsLast(Long::compareTo)))
                .map(this::mapToResponse)
                .toList();
    }

    private SubjectMarkResponse mapToResponse(SubjectMark mark) {
        return SubjectMarkResponse.builder()
                .id(mark.getId())
                .studentId(mark.getStudent().getStudentId())
                .subjectCode(mark.getSubjectCode())
                .subjectName(mark.getSubjectName())
                .semester(mark.getSemester())
                .marks(mark.getMarks())
                .grade(mark.getGrade())
                .build();
    }
}
