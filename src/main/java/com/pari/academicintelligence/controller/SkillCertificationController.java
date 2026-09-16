package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.SkillCertificationRequest;
import com.pari.academicintelligence.dto.SkillCertificationResponse;
import com.pari.academicintelligence.service.SkillCertificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/skills")
@RequiredArgsConstructor
public class SkillCertificationController {

    private final SkillCertificationService skillCertificationService;

    @PostMapping("/{studentId}")
    public ResponseEntity<SkillCertificationResponse> addSkillCertification(
            @PathVariable String studentId,
            @Valid @RequestBody SkillCertificationRequest request) {
        SkillCertificationResponse response = skillCertificationService.addSkillCertification(studentId, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<List<SkillCertificationResponse>> getSkillCertifications(@PathVariable String studentId) {
        List<SkillCertificationResponse> responseList = skillCertificationService.getSkillCertifications(studentId);
        return ResponseEntity.ok(responseList);
    }
}
