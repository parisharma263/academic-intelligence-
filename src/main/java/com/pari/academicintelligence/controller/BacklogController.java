package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.BacklogRequest;
import com.pari.academicintelligence.dto.BacklogResponse;
import com.pari.academicintelligence.service.BacklogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/backlogs")
@RequiredArgsConstructor
public class BacklogController {

    private final BacklogService backlogService;

    @PostMapping("/{studentId}")
    public ResponseEntity<BacklogResponse> addBacklog(
            @PathVariable String studentId,
            @Valid @RequestBody BacklogRequest request) {
        BacklogResponse response = backlogService.addBacklog(studentId, request);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<List<BacklogResponse>> getBacklogs(@PathVariable String studentId) {
        List<BacklogResponse> responseList = backlogService.getBacklogs(studentId);
        return ResponseEntity.ok(responseList);
    }
}
