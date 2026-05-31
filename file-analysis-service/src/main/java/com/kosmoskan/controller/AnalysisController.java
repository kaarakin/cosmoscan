package com.kosmoskan.controller;

import com.kosmoskan.dto.ReportDto;
import com.kosmoskan.service.AnalysisService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Analysis", description = "File analysis and report operations")
public class AnalysisController {

    private final AnalysisService analysisService;

    @PostMapping("/analyse")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Trigger analysis of an uploaded work (called internally by gateway)")
    public ReportDto.Response analyseWork(@RequestBody ReportDto.AnalyseRequest request) {
        return analysisService.analyseWork(request);
    }

    @GetMapping("/works/{workId}/reports")
    @Operation(summary = "Get all reports for a specific work")
    public List<ReportDto.Response> getReportsForWork(@PathVariable Long workId) {
        return analysisService.getReportsForWork(workId);
    }

    @GetMapping("/works/{workId}/reports/latest")
    @Operation(summary = "Get the latest report for a specific work")
    public ReportDto.Response getLatestReport(@PathVariable Long workId) {
        return analysisService.getLatestReportForWork(workId);
    }

    @GetMapping("/reports/{reportId}")
    @Operation(summary = "Get a specific report by ID")
    public ReportDto.Response getReport(@PathVariable Long reportId) {
        return analysisService.getReport(reportId);
    }

    @GetMapping("/reports")
    @Operation(summary = "Get all reports (teacher dashboard)")
    public List<ReportDto.Response> getAllReports() {
        return analysisService.getAllReports();
    }

}
