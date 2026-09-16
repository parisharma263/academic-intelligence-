package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.dto.PredictionHistoryResponse;

import java.util.List;

public interface PredictionService {

    MLPredictionResponse generatePrediction(String studentId);

    List<PredictionHistoryResponse> getPredictionHistory(String studentId);
}
