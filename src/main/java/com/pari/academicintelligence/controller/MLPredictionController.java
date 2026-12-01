package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.dto.PredictionHistoryResponse;
import com.pari.academicintelligence.service.MLClientService;
import com.pari.academicintelligence.service.PredictionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/predictions")
@RequiredArgsConstructor
public class MLPredictionController {

    private final MLClientService mlClientService;
    private final PredictionService predictionService;

    @PostMapping
    public ResponseEntity<MLPredictionResponse> generatePrediction(@Valid @RequestBody MLPredictionRequest request) {
        MLPredictionResponse response = mlClientService.predict(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<MLPredictionResponse> generatePredictionForStudent(@PathVariable String studentId) {
        MLPredictionResponse response = predictionService.generatePrediction(studentId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{studentId}/advisory")
    public ResponseEntity<MLPredictionResponse> getPredictionWithFallback(@PathVariable String studentId) {
        MLPredictionResponse response = predictionService.generatePredictionWithFallback(studentId);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{studentId}/recalculate")
    @PreAuthorize("hasAnyRole('FACULTY', 'ADMIN')")
    public ResponseEntity<MLPredictionResponse> recalculatePrediction(@PathVariable String studentId) {
        MLPredictionResponse response = predictionService.recalculatePredictionWithFallback(studentId);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{studentId}/history")
    public ResponseEntity<List<PredictionHistoryResponse>> getPredictionHistory(@PathVariable String studentId) {
        List<PredictionHistoryResponse> history = predictionService.getPredictionHistory(studentId);
        return ResponseEntity.ok(history);
    }
}
