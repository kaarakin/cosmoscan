package com.kosmoskan.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kosmoskan.dto.ReportDto;
import com.kosmoskan.entity.Report;
import com.kosmoskan.repository.ReportRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AnalysisControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ReportRepository reportRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @AfterEach
    void cleanup() {
        reportRepository.deleteAll();
    }

    @Test
    void analyseWork_validTxt_returnsCreatedReport() throws Exception {
        ReportDto.AnalyseRequest request = ReportDto.AnalyseRequest.builder()
                .workId(100L)
                .fileName("homework.txt")
                .fileSize(512L)
                .filePath("/tmp/homework.txt")
                .build();

        mockMvc.perform(post("/api/analyse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.workId").value(100))
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.formatOk").value(true))
                .andExpect(jsonPath("$.fileSizeOk").value(true));
    }

    @Test
    void analyseWork_zipFile_returnsNeedsRevision() throws Exception {
        ReportDto.AnalyseRequest request = ReportDto.AnalyseRequest.builder()
                .workId(101L)
                .fileName("archive.zip")
                .fileSize(300L)
                .filePath("/tmp/archive.zip")
                .build();

        mockMvc.perform(post("/api/analyse")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("NEEDS_REVISION"))
                .andExpect(jsonPath("$.formatOk").value(false));
    }

    @Test
    void getReportsForWork_existingReports_returnsList() throws Exception {
        reportRepository.save(Report.builder()
                .workId(200L)
                .status(Report.ReportStatus.ACCEPTED)
                .fileSizeOk(true)
                .formatOk(true)
                .fileSizeBytes(1024L)
                .fileFormat("pdf")
                .remarks("Замечания отсутствуют.")
                .createdAt(OffsetDateTime.now())
                .build());

        mockMvc.perform(get("/api/works/200/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].workId").value(200));
    }

    @Test
    void getLatestReport_noReport_returns404() throws Exception {
        mockMvc.perform(get("/api/works/99999/reports/latest"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllReports_returnsAllStoredReports() throws Exception {
        reportRepository.save(Report.builder()
                .workId(300L)
                .status(Report.ReportStatus.NEEDS_REVISION)
                .fileSizeOk(false)
                .formatOk(true)
                .fileSizeBytes(2_000_000L)
                .fileFormat("pdf")
                .remarks("Размер превышает лимит.")
                .createdAt(OffsetDateTime.now())
                .build());

        mockMvc.perform(get("/api/reports"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }
}
