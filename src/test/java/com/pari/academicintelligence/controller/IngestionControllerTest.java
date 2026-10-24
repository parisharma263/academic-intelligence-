package com.pari.academicintelligence.controller;

import com.pari.academicintelligence.dto.CsvUploadResponse;
import com.pari.academicintelligence.dto.IngestionCommitRequest;
import com.pari.academicintelligence.dto.IngestionPreviewResponse;
import com.pari.academicintelligence.service.IngestionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class IngestionControllerTest {

    private MockMvc mockMvc;

    @Mock
    private IngestionService ingestionService;

    @InjectMocks
    private IngestionController ingestionController;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(ingestionController).build();
    }

    @Test
    void downloadTemplate_Success_ReturnsCsv() throws Exception {
        when(ingestionService.getCsvTemplate()).thenReturn("student_id,name,email,semester,cgpa\n");

        mockMvc.perform(get("/api/ingestion/template"))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv"))
                .andExpect(content().string("student_id,name,email,semester,cgpa\n"));
    }

    @Test
    void previewCsv_Success_ReturnsPreview() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "test.csv", "text/csv", "dummy,content".getBytes());
        IngestionPreviewResponse preview = IngestionPreviewResponse.builder()
                .totalRows(1)
                .validRowCount(1)
                .invalidRowCount(0)
                .rows(Collections.emptyList())
                .build();

        when(ingestionService.previewCsv(any())).thenReturn(preview);

        mockMvc.perform(multipart("/api/ingestion/preview").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRows").value(1))
                .andExpect(jsonPath("$.validRowCount").value(1));
    }

    @Test
    void commitBatch_Success_ReturnsUploadResponse() throws Exception {
        CsvUploadResponse uploadRes = CsvUploadResponse.builder()
                .totalRows(2)
                .successfulRows(2)
                .failedRows(0)
                .build();

        when(ingestionService.commitBatch(any(IngestionCommitRequest.class))).thenReturn(uploadRes);

        mockMvc.perform(post("/api/ingestion/commit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rowsToCommit\": []}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successfulRows").value(2));
    }
}
