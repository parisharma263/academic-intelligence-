package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.AnalyticsOverviewResponse;
import com.pari.academicintelligence.dto.CorrelationResponse;
import com.pari.academicintelligence.dto.EarlyWarningStudentResponse;
import com.pari.academicintelligence.dto.WeakSubjectResponse;

import java.util.List;

public interface AnalyticsService {
    List<WeakSubjectResponse> getWeakSubjects(String studentIdentifier);
    CorrelationResponse getAttendancePerformanceCorrelation();
    List<EarlyWarningStudentResponse> getEarlyWarningQueue(String riskLevel, Double maxAttendance, Integer minBacklogs);
    AnalyticsOverviewResponse getInstitutionalOverview();
}
