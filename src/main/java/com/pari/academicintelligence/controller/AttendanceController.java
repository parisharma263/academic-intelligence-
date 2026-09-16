package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.AttendanceRequest;
import com.pari.academicintelligence.dto.AttendanceResponse;
import com.pari.academicintelligence.service.AttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/{studentId}")
    public ResponseEntity<AttendanceResponse> addAttendance(
            @PathVariable String studentId,
            @Valid @RequestBody AttendanceRequest request) {
        AttendanceResponse response = attendanceService.addAttendance(studentId, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<List<AttendanceResponse>> getAttendance(@PathVariable String studentId) {
        List<AttendanceResponse> responseList = attendanceService.getAttendance(studentId);
        return ResponseEntity.ok(responseList);
    }
}
