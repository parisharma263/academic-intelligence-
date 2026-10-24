package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.AnalyticsOverviewResponse;
import com.pari.academicintelligence.dto.CorrelationResponse;
import com.pari.academicintelligence.dto.EarlyWarningStudentResponse;
import com.pari.academicintelligence.dto.WeakSubjectResponse;
import com.pari.academicintelligence.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/weak-subjects/{studentId}")
    public ResponseEntity<List<WeakSubjectResponse>> getWeakSubjects(@PathVariable String studentId) {
        List<WeakSubjectResponse> response = analyticsService.getWeakSubjects(studentId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/correlation")
    public ResponseEntity<CorrelationResponse> getAttendanceCorrelation() {
        CorrelationResponse response = analyticsService.getAttendancePerformanceCorrelation();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/early-warning-queue")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<List<EarlyWarningStudentResponse>> getEarlyWarningQueue(
            @RequestParam(required = false) String riskLevel,
            @RequestParam(required = false) Double maxAttendance,
            @RequestParam(required = false) Integer minBacklogs
    ) {
        List<EarlyWarningStudentResponse> queue = analyticsService.getEarlyWarningQueue(riskLevel, maxAttendance, minBacklogs);
        return ResponseEntity.ok(queue);
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<AnalyticsOverviewResponse> getInstitutionalOverview() {
        AnalyticsOverviewResponse response = analyticsService.getInstitutionalOverview();
        return ResponseEntity.ok(response);
    }
}
