package com.pari.academicintelligence.service.impl;

import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.exception.MLServiceException;
import com.pari.academicintelligence.service.MLClientService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class MLClientServiceImpl implements MLClientService {

    private final RestClient mlRestClient;
    private final Validator validator;

    @Override
    public MLPredictionResponse predict(MLPredictionRequest request) {
        validateRequest(request);

        try {
            MLPredictionResponse response = mlRestClient.post()
                    .uri("/predict")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(request)
                    .retrieve()
                    .body(MLPredictionResponse.class);

            if (isEmptyResponse(response)) {
                throw new MLServiceException("Received empty response from ML service");
            }
            return response;
        } catch (MLServiceException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Failed to connect to ML service: {}", ex.getMessage());
            throw new MLServiceException("Unable to process prediction request with ML microservice", ex);
        }
    }

    private void validateRequest(MLPredictionRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Prediction request cannot be null");
        }

        Set<ConstraintViolation<MLPredictionRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException("Invalid prediction request", violations);
        }
    }

    private boolean isEmptyResponse(MLPredictionResponse response) {
        if (response == null) {
            return true;
        }
        return response.getDropoutRisk() == null
                && response.getPlacementProbability() == null
                && !StringUtils.hasText(response.getRiskLevel())
                && !StringUtils.hasText(response.getRecommendation());
    }
}
