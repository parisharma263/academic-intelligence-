package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.AttendanceRequest;
import com.pari.academicintelligence.dto.AttendanceResponse;

import java.util.List;

public interface AttendanceService {

    AttendanceResponse addAttendance(String studentIdentifier, AttendanceRequest request);

    List<AttendanceResponse> getAttendance(String studentIdentifier);
}
