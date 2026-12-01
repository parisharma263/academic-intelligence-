package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.dto.PredictionHistoryResponse;

import java.util.List;

public interface PredictionService {

    MLPredictionResponse generatePrediction(String studentId);

    MLPredictionResponse generatePredictionWithFallback(String studentId);

    MLPredictionResponse recalculatePredictionWithFallback(String studentId);

    MLPredictionResponse ensureSystemPrediction(String studentId, boolean forceRecalculate);

    MLPredictionResponse computeHeuristicPrediction(MLPredictionRequest request);

    List<PredictionHistoryResponse> getPredictionHistory(String studentId);
}
