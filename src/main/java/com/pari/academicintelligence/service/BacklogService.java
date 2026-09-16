package com.pari.academicintelligence.service;

import com.pari.academicintelligence.dto.BacklogRequest;
import com.pari.academicintelligence.dto.BacklogResponse;

import java.util.List;

public interface BacklogService {

    BacklogResponse addBacklog(String studentIdentifier, BacklogRequest request);

    List<BacklogResponse> getBacklogs(String studentIdentifier);
}
