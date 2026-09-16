package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.SubjectMarkRequest;
import com.pari.academicintelligence.dto.SubjectMarkResponse;

import java.util.List;

public interface SubjectMarkService {

    SubjectMarkResponse addSubjectMark(String studentIdentifier, SubjectMarkRequest request);

    List<SubjectMarkResponse> getSubjectMarks(String studentIdentifier);
}
