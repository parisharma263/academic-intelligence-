package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.MLPredictionRequest;

public interface MLFeatureBuilderService {

    MLPredictionRequest buildFeatures(String studentIdentifier);
}
