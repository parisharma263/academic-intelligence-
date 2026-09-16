package com.pari.academicintelligence.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pari.academicintelligence.dto.MLPredictionRequest;
import com.pari.academicintelligence.dto.MLPredictionResponse;
import com.pari.academicintelligence.exception.MLServiceException;
import com.pari.academicintelligence.service.impl.MLClientServiceImpl;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class MLClientServiceTest {

    private static final String ML_BASE_URL = "http://ml-test.local:8000";

    private MockRestServiceServer mockServer;
    private MLClientServiceImpl mlClientService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private MLPredictionRequest request;
    private MLPredictionResponse expectedResponse;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        RestClient restClient = builder.baseUrl(ML_BASE_URL).build();
        mlClientService = new MLClientServiceImpl(restClient, validator);

        request = MLPredictionRequest.builder()
                .studentId("STU1001")
                .currentCgpa(8.5)
                .attendancePercentage(92.0)
                .backlogCount(0)
                .semester(5)
                .totalCredits(24)
                .earnedCredits(22)
                .averageSubjectMarks(80.0)
                .build();

        expectedResponse = MLPredictionResponse.builder()
                .studentId("STU1001")
                .dropoutRisk(0.05)
                .placementProbability(0.92)
                .riskLevel("LOW")
                .recommendation("Maintain high performance")
                .build();
    }

    @Test
    void predict_Success_MapsJsonResponseToMLPredictionResponse() throws Exception {
        mockServer.expect(requestTo(ML_BASE_URL + "/predict"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andExpect(header(org.springframework.http.HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
                .andExpect(jsonPath("$.studentId").value("STU1001"))
                .andExpect(jsonPath("$.currentCgpa").value(8.5))
                .andExpect(jsonPath("$.attendancePercentage").value(92.0))
                .andExpect(jsonPath("$.backlogCount").value(0))
                .andExpect(jsonPath("$.semester").value(5))
                .andExpect(jsonPath("$.totalCredits").value(24))
                .andExpect(jsonPath("$.earnedCredits").value(22))
                .andExpect(jsonPath("$.averageSubjectMarks").value(80.0))
                .andRespond(withSuccess(objectMapper.writeValueAsString(expectedResponse), MediaType.APPLICATION_JSON));

        MLPredictionResponse response = mlClientService.predict(request);

        assertNotNull(response);
        assertEquals("STU1001", response.getStudentId());
        assertEquals(0.05, response.getDropoutRisk());
        assertEquals(0.92, response.getPlacementProbability());
        assertEquals("LOW", response.getRiskLevel());
        assertEquals("Maintain high performance", response.getRecommendation());

        mockServer.verify();
    }

    @Test
    void predict_ServerFailure_ThrowsMLServiceException() {
        mockServer.expect(requestTo(ML_BASE_URL + "/predict"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        MLServiceException ex = assertThrows(MLServiceException.class, () -> mlClientService.predict(request));
        assertTrue(ex.getMessage().contains("Unable to process prediction request"));

        mockServer.verify();
    }

    @Test
    void predict_ConnectionFailure_ThrowsMLServiceException() {
        mockServer.expect(requestTo(ML_BASE_URL + "/predict"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withException(new java.io.IOException("Connection refused")));

        MLServiceException ex = assertThrows(MLServiceException.class, () -> mlClientService.predict(request));
        assertTrue(ex.getMessage().contains("Unable to process prediction request"));

        mockServer.verify();
    }

    @Test
    void predict_NullBodyResponse_ThrowsMLServiceException() {
        mockServer.expect(requestTo(ML_BASE_URL + "/predict"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        MLServiceException ex = assertThrows(MLServiceException.class, () -> mlClientService.predict(request));
        assertEquals("Received empty response from ML service", ex.getMessage());

        mockServer.verify();
    }

    @Test
    void predict_EmptyPredictionFields_ThrowsMLServiceException() throws Exception {
        MLPredictionResponse emptyResponse = MLPredictionResponse.builder()
                .studentId("STU1001")
                .build();

        mockServer.expect(requestTo(ML_BASE_URL + "/predict"))
                .andExpect(method(org.springframework.http.HttpMethod.POST))
                .andRespond(withSuccess(objectMapper.writeValueAsString(emptyResponse), MediaType.APPLICATION_JSON));

        MLServiceException ex = assertThrows(MLServiceException.class, () -> mlClientService.predict(request));
        assertEquals("Received empty response from ML service", ex.getMessage());

        mockServer.verify();
    }

    @Test
    void predict_NullRequest_ThrowsIllegalArgumentException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> mlClientService.predict(null));
        assertEquals("Prediction request cannot be null", ex.getMessage());
        mockServer.verify();
    }

    @Test
    void predict_InvalidRequest_ThrowsConstraintViolationWithoutCallingMl() {
        MLPredictionRequest invalid = MLPredictionRequest.builder()
                .studentId("")
                .currentCgpa(11.0)
                .attendancePercentage(null)
                .backlogCount(-1)
                .semester(5)
                .build();

        assertThrows(jakarta.validation.ConstraintViolationException.class,
                () -> mlClientService.predict(invalid));
        mockServer.verify();
    }
}
