package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;

public interface MLClientService {

    MLPredictionResponse predict(MLPredictionRequest request);
}
