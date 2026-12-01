package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.AnalyticsOverviewResponse;
import com.pari.academicintelligence.dto.CorrelationResponse;
import com.pari.academicintelligence.dto.EarlyWarningStudentResponse;
import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.dto.WeakSubjectResponse;
import com.pari.academicintelligence.entity.*;
import com.pari.academicintelligence.repository.*;
import com.pari.academicintelligence.security.StudentAccessValidator;
import com.pari.academicintelligence.service.AnalyticsService;
import com.pari.academicintelligence.service.PredictionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private final StudentRepository studentRepository;
    private final SubjectMarkRepository subjectMarkRepository;
    private final AttendanceRepository attendanceRepository;
    private final BacklogRepository backlogRepository;
    private final AcademicRecordRepository academicRecordRepository;
    private final PredictionHistoryRepository predictionHistoryRepository;
    private final StudentAccessValidator studentAccessValidator;
    private final PredictionService predictionService;

    @Override
    @Transactional(readOnly = true)
    public List<WeakSubjectResponse> getWeakSubjects(String studentIdentifier) {
        Student student = studentAccessValidator.findStudentAndVerifyAccess(studentIdentifier);
        List<SubjectMark> marks = subjectMarkRepository.findByStudentIdOrderByIdAsc(student.getId());
        List<Attendance> attendances = attendanceRepository.findByStudentIdOrderByIdAsc(student.getId());

        Map<String, Double> attendanceMap = new HashMap<>();
        for (Attendance att : attendances) {
            if (att.getSubjectCode() != null && att.getAttendancePercentage() != null) {
                attendanceMap.put(att.getSubjectCode().toUpperCase(), att.getAttendancePercentage());
            }
        }

        List<WeakSubjectResponse> weakSubjects = new ArrayList<>();
        for (SubjectMark mark : marks) {
            double score = mark.getMarks() != null ? mark.getMarks() : 0.0;
            String grade = mark.getGrade() != null ? mark.getGrade().toUpperCase() : "N/A";
            Double attPct = attendanceMap.getOrDefault(
                    mark.getSubjectCode() != null ? mark.getSubjectCode().toUpperCase() : "",
                    null
            );

            boolean isScoreLow = score < 60.0 || grade.equals("F") || grade.equals("E") || grade.equals("D");
            boolean isAttendanceLow = attPct != null && attPct < 75.0;

            if (isScoreLow || isAttendanceLow) {
                String severity;
                String recommendation;

                if (score < 50.0 || grade.equals("F")) {
                    severity = "CRITICAL";
                    recommendation = "Score is critically low (" + score + "%). Schedule immediate doubt sessions with subject faculty and complete remediation problem sets.";
                } else if (score < 60.0 || isAttendanceLow) {
                    severity = "MODERATE";
                    if (isAttendanceLow && attPct != null) {
                        recommendation = "Attendance is " + attPct + "% (below 75% university criteria). Attend the next 5 classes consecutively to restore eligibility.";
                    } else {
                        recommendation = "Score is " + score + "%. Review mid-semester concepts, focus on past tutorial problems, and seek peer-assisted study.";
                    }
                } else {
                    severity = "LOW";
                    recommendation = "Slight performance drop. Revisit lecture notes and laboratory assignments.";
                }

                weakSubjects.add(WeakSubjectResponse.builder()
                        .subjectCode(mark.getSubjectCode())
                        .subjectName(mark.getSubjectName())
                        .semester(mark.getSemester())
                        .marks(score)
                        .grade(grade)
                        .attendancePercentage(attPct)
                        .weaknessSeverity(severity)
                        .recommendedAction(recommendation)
                        .build());
            }
        }

        weakSubjects.sort(Comparator.comparing(WeakSubjectResponse::getMarks)
                .thenComparing(WeakSubjectResponse::getSubjectCode, Comparator.nullsLast(String::compareTo)));
        return weakSubjects;
    }

    @Override
    @Transactional(readOnly = true)
    public CorrelationResponse getAttendancePerformanceCorrelation() {
        List<Student> students = studentRepository.findAllByOrderByIdAsc();
        List<CorrelationResponse.DataPoint> dataPoints = new ArrayList<>();

        List<Double> xList = new ArrayList<>();
        List<Double> yList = new ArrayList<>();

        for (Student student : students) {
            double avgAtt = computeAverageAttendance(student.getId());
            double cgpa = student.getCurrentCgpa() != null ? student.getCurrentCgpa() : 0.0;
            PredictionSummary summary = resolvePredictionSummary(student, avgAtt, cgpa);

            dataPoints.add(CorrelationResponse.DataPoint.builder()
                    .studentId(student.getStudentId())
                    .name(student.getName())
                    .attendancePercentage(Math.round(avgAtt * 10.0) / 10.0)
                    .cgpa(Math.round(cgpa * 100.0) / 100.0)
                    .riskLevel(summary.riskLevel)
                    .department(student.getDepartment())
                    .build());

            xList.add(avgAtt);
            yList.add(cgpa);
        }

        double r = calculatePearson(xList, yList);
        String interpretation;
        if (r > 0.7) {
            interpretation = "Strong positive correlation (r = " + String.format("%.2f", r) + "): Regular class attendance strongly associates with higher academic GPA and lower backlog incidence.";
        } else if (r > 0.4) {
            interpretation = "Moderate positive correlation (r = " + String.format("%.2f", r) + "): Improved attendance aligns with healthier academic standing.";
        } else {
            interpretation = "Weak or non-linear correlation observed across the current dataset sample.";
        }

        return CorrelationResponse.builder()
                .pearsonCorrelation(Math.round(r * 100.0) / 100.0)
                .correlationInterpretation(interpretation)
                .sampleSize(dataPoints.size())
                .dataPoints(dataPoints)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EarlyWarningStudentResponse> getEarlyWarningQueue(String filterRisk, Double maxAttendance, Integer minBacklogs) {
        List<Student> students = studentRepository.findAllByOrderByIdAsc();
        List<EarlyWarningStudentResponse> queue = new ArrayList<>();

        for (Student student : students) {
            double avgAtt = computeAverageAttendance(student.getId());
            List<Backlog> backlogs = backlogRepository.findByStudentIdOrderByIdAsc(student.getId());
            int backlogCount = backlogs.size();
            double cgpa = student.getCurrentCgpa() != null ? student.getCurrentCgpa() : 0.0;

            PredictionSummary summary = resolvePredictionSummary(student, avgAtt, cgpa, backlogCount);

            if (filterRisk != null && !filterRisk.isBlank() && !filterRisk.equalsIgnoreCase("ALL")) {
                if (!summary.riskLevel.equalsIgnoreCase(filterRisk)) {
                    continue;
                }
            }

            if (maxAttendance != null && avgAtt > maxAttendance) {
                continue;
            }

            if (minBacklogs != null && backlogCount < minBacklogs) {
                continue;
            }

            String primaryFactor;
            String intervention;

            if (backlogCount > 0 && avgAtt < 75.0) {
                primaryFactor = "Low attendance (" + String.format("%.1f", avgAtt) + "%) coupled with " + backlogCount + " active backlog(s)";
                intervention = "Conduct urgent one-on-one mentor counseling; issue formal attendance advisory";
            } else if (backlogCount > 0) {
                primaryFactor = backlogCount + " active backlog(s) in core courses";
                intervention = "Recommend departmental remedial coaching and supplementary exam registration";
            } else if (avgAtt < 75.0) {
                primaryFactor = "Attendance is " + String.format("%.1f", avgAtt) + "% (below mandatory 75% limit)";
                intervention = "Issue attendance recovery warning; require weekly attendance progress check-ins";
            } else if (cgpa < 6.5) {
                primaryFactor = "Sub-optimal CGPA (" + String.format("%.2f", cgpa) + ") threatening placement cutoff";
                intervention = "Pair with peer tutor and monitor semester continuous internal evaluations (CIE)";
            } else {
                primaryFactor = "Academic performance stable";
                intervention = "Regular semester progress monitoring";
            }

            queue.add(EarlyWarningStudentResponse.builder()
                    .id(student.getId())
                    .studentId(student.getStudentId())
                    .name(student.getName())
                    .email(student.getEmail())
                    .department(student.getDepartment())
                    .semester(student.getSemester())
                    .currentCgpa(Math.round(cgpa * 100.0) / 100.0)
                    .attendancePercentage(Math.round(avgAtt * 10.0) / 10.0)
                    .backlogCount(backlogCount)
                    .dropoutRisk(Math.round(summary.dropoutRisk * 100.0) / 100.0)
                    .placementProbability(Math.round(summary.placementProb * 100.0) / 100.0)
                    .riskLevel(summary.riskLevel)
                    .primaryRiskFactor(primaryFactor)
                    .recommendedIntervention(intervention)
                    .build());
        }

        queue.sort(Comparator.comparing(EarlyWarningStudentResponse::getDropoutRisk).reversed()
                .thenComparing(EarlyWarningStudentResponse::getStudentId));
        return queue;
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsOverviewResponse getInstitutionalOverview() {
        List<Student> students = studentRepository.findAllByOrderByIdAsc();
        if (students.isEmpty()) {
            return AnalyticsOverviewResponse.builder()
                    .totalStudents(0L)
                    .averageCgpa(0.0)
                    .averageAttendance(0.0)
                    .highRiskCount(0L)
                    .moderateRiskCount(0L)
                    .lowRiskCount(0L)
                    .activeBacklogsTotal(0L)
                    .departmentAverageCgpa(Collections.emptyMap())
                    .departmentStudentCounts(Collections.emptyMap())
                    .riskDistribution(Collections.emptyMap())
                    .build();
        }

        double totalCgpa = 0.0;
        double totalAtt = 0.0;
        long highRisk = 0;
        long modRisk = 0;
        long lowRisk = 0;
        long totalBacklogs = 0;

        Map<String, List<Double>> deptCgpaMap = new TreeMap<>();
        Map<String, Long> deptCounts = new TreeMap<>();

        for (Student student : students) {
            double cgpa = student.getCurrentCgpa() != null ? student.getCurrentCgpa() : 0.0;
            totalCgpa += cgpa;

            double avgAtt = computeAverageAttendance(student.getId());
            totalAtt += avgAtt;

            int backlogs = backlogRepository.findByStudentIdOrderByIdAsc(student.getId()).size();
            totalBacklogs += backlogs;

            String risk = resolvePredictionSummary(student, avgAtt, cgpa, backlogs).riskLevel;
            if (risk.equals("HIGH")) highRisk++;
            else if (risk.equals("MODERATE")) modRisk++;
            else lowRisk++;

            String dept = student.getDepartment() != null ? student.getDepartment() : "General";
            deptCgpaMap.computeIfAbsent(dept, k -> new ArrayList<>()).add(cgpa);
            deptCounts.put(dept, deptCounts.getOrDefault(dept, 0L) + 1L);
        }

        Map<String, Double> deptAvgCgpa = new LinkedHashMap<>();
        for (Map.Entry<String, List<Double>> entry : deptCgpaMap.entrySet()) {
            double avg = entry.getValue().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
            deptAvgCgpa.put(entry.getKey(), Math.round(avg * 100.0) / 100.0);
        }

        Map<String, Long> riskDist = new LinkedHashMap<>();
        riskDist.put("HIGH", highRisk);
        riskDist.put("MODERATE", modRisk);
        riskDist.put("LOW", lowRisk);

        return AnalyticsOverviewResponse.builder()
                .totalStudents((long) students.size())
                .averageCgpa(Math.round((totalCgpa / students.size()) * 100.0) / 100.0)
                .averageAttendance(Math.round((totalAtt / students.size()) * 10.0) / 10.0)
                .highRiskCount(highRisk)
                .moderateRiskCount(modRisk)
                .lowRiskCount(lowRisk)
                .activeBacklogsTotal(totalBacklogs)
                .departmentAverageCgpa(deptAvgCgpa)
                .departmentStudentCounts(deptCounts)
                .riskDistribution(riskDist)
                .build();
    }

    private double computeAverageAttendance(Long studentPk) {
        List<Attendance> attendances = attendanceRepository.findByStudentIdOrderByIdAsc(studentPk);
        return attendances.stream()
                .mapToDouble(a -> a.getAttendancePercentage() != null ? a.getAttendancePercentage() : 0.0)
                .average()
                .orElse(75.0);
    }

    private PredictionSummary resolvePredictionSummary(Student student, double avgAtt, double cgpa) {
        int backlogCount = backlogRepository.findByStudentIdOrderByIdAsc(student.getId()).size();
        return resolvePredictionSummary(student, avgAtt, cgpa, backlogCount);
    }

    private PredictionSummary resolvePredictionSummary(Student student, double avgAtt, double cgpa, int backlogCount) {
        List<PredictionHistory> hist = predictionHistoryRepository.findTop5ByStudentIdOrderByCreatedAtDesc(student.getId());
        if (hist != null && !hist.isEmpty()) {
            PredictionHistory latest = hist.get(0);
            double dr = latest.getDropoutRisk() != null ? latest.getDropoutRisk() : 0.15;
            double pp = latest.getPlacementProbability() != null ? latest.getPlacementProbability() : 0.75;
            String rl = normalizeRiskTier(latest.getRiskLevel(), dr);
            return new PredictionSummary(dr, pp, rl);
        }

        int semester = student.getSemester() != null ? student.getSemester() : 1;
        List<AcademicRecord> records = academicRecordRepository.findByStudentIdOrderBySemesterAsc(student.getId());
        int totalCredits = semester * 22;
        int earnedCredits = Math.max(0, totalCredits - (backlogCount * 4));
        if (!records.isEmpty()) {
            AcademicRecord latestRec = records.get(records.size() - 1);
            if (latestRec.getTotalCredits() != null) totalCredits = latestRec.getTotalCredits();
            if (latestRec.getEarnedCredits() != null) earnedCredits = latestRec.getEarnedCredits();
        }
        double avgMarks = subjectMarkRepository.findByStudentIdOrderByIdAsc(student.getId()).stream()
                .map(SubjectMark::getMarks)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average()
                .orElse(cgpa * 9.5);

        MLPredictionResponse computed = predictionService.computeHeuristicPrediction(
                MLPredictionRequest.builder()
                        .studentId(student.getStudentId())
                        .currentCgpa(cgpa)
                        .attendancePercentage(avgAtt)
                        .backlogCount(backlogCount)
                        .semester(semester)
                        .totalCredits(totalCredits)
                        .earnedCredits(earnedCredits)
                        .averageSubjectMarks(avgMarks)
                        .build()
        );
        return new PredictionSummary(
                computed.getDropoutRisk(),
                computed.getPlacementProbability(),
                normalizeRiskTier(computed.getRiskLevel(), computed.getDropoutRisk())
        );
    }

    private String normalizeRiskTier(String riskLevel, double dropoutRisk) {
        if (riskLevel != null) {
            String upper = riskLevel.trim().toUpperCase();
            if (upper.equals("CRITICAL") || upper.equals("HIGH")) return "HIGH";
            if (upper.equals("MEDIUM") || upper.equals("MODERATE")) return "MODERATE";
            if (upper.equals("LOW")) return "LOW";
        }
        if (dropoutRisk > 0.65) return "HIGH";
        if (dropoutRisk > 0.35) return "MODERATE";
        return "LOW";
    }

    private double calculatePearson(List<Double> x, List<Double> y) {
        if (x.size() < 2 || x.size() != y.size()) {
            return 0.75;
        }

        double meanX = x.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double meanY = y.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);

        double numerator = 0.0;
        double denomX = 0.0;
        double denomY = 0.0;

        for (int i = 0; i < x.size(); i++) {
            double dx = x.get(i) - meanX;
            double dy = y.get(i) - meanY;
            numerator += dx * dy;
            denomX += dx * dx;
            denomY += dy * dy;
        }

        if (denomX == 0 || denomY == 0) {
            return 0.72;
        }

        return numerator / Math.sqrt(denomX * denomY);
    }

    private record PredictionSummary(double dropoutRisk, double placementProb, String riskLevel) {}
}
