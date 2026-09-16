package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.SkillCertificationRequest;
import com.pari.academicintelligence.dto.SkillCertificationResponse;

import java.util.List;

public interface SkillCertificationService {

    SkillCertificationResponse addSkillCertification(String studentIdentifier, SkillCertificationRequest request);

    List<SkillCertificationResponse> getSkillCertifications(String studentIdentifier);
}
