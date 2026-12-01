package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.BacklogRequest;
import com.pari.academicintelligence.dto.BacklogResponse;
import com.pari.academicintelligence.entity.Backlog;
import com.pari.academicintelligence.entity.Student;
import com.pari.academicintelligence.repository.BacklogRepository;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.BacklogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class BacklogServiceImpl implements BacklogService {

    private final BacklogRepository backlogRepository;
    private final StudentAccessValidator accessValidator;

    @Override
    @Transactional
    public BacklogResponse addBacklog(String studentIdentifier, BacklogRequest request) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);

        Backlog backlog = Backlog.builder()
                .student(student)
                .subjectCode(request.getSubjectCode())
                .subjectName(request.getSubjectName())
                .semester(request.getSemester())
                .status(request.getStatus())
                .build();

        Backlog savedBacklog = backlogRepository.save(backlog);
        return mapToResponse(savedBacklog);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BacklogResponse> getBacklogs(String studentIdentifier) {
        Student student = accessValidator.findStudentAndVerifyAccess(studentIdentifier);
        List<Backlog> backlogs = backlogRepository.findByStudentId(student.getId());
        return backlogs.stream()
                .sorted(Comparator.comparing(Backlog::getId, Comparator.nullsLast(Long::compareTo)))
                .map(this::mapToResponse)
                .toList();
    }

    private BacklogResponse mapToResponse(Backlog backlog) {
        return BacklogResponse.builder()
                .id(backlog.getId())
                .studentId(backlog.getStudent().getStudentId())
                .subjectCode(backlog.getSubjectCode())
                .subjectName(backlog.getSubjectName())
                .semester(backlog.getSemester())
                .status(backlog.getStatus())
                .build();
    }
}
