package com.kosmoskan.controller;

import com.kosmoskan.client.FileAnalysisServiceClient;
import com.kosmoskan.client.FileStoringServiceClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "KosmoSkan Gateway", description = "Central entry point for all client requests")
public class GatewayController {

    private final FileStoringServiceClient storingClient;
    private final FileAnalysisServiceClient analysisClient;

    /**
     * Main upload endpoint: stores file then immediately triggers analysis.
     */
    @PostMapping(value = "/works", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload student work and trigger automatic analysis")
    public ResponseEntity<Map<String, Object>> uploadWork(
            @RequestParam("studentName") String studentName,
            @RequestParam("file") MultipartFile file
    ) throws IOException {
        log.info("Gateway: upload request from student '{}'", studentName);

        // 1. Store file
        Map<String, Object> workResponse;
        try {
            workResponse = storingClient.uploadWork(studentName, file);
        } catch (Exception e) {
            log.error("File storing service error: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "File storing service is currently unavailable. Please try again later.");
        }

        Long workId = getLong(workResponse, "id");
        String filePath = (String) workResponse.get("filePath");
        Long fileSize = getLong(workResponse, "fileSize");
        String fileName = (String) workResponse.get("fileName");

        // 2. Trigger analysis (best-effort — work is saved regardless)
        Map<String, Object> reportResponse = null;
        try {
            reportResponse = analysisClient.triggerAnalysis(workId, filePath, fileSize, fileName);
        } catch (Exception e) {
            log.warn("Analysis service error for workId={}: {}. Work saved but not analysed.", workId, e.getMessage());
        }

        // 3. Build combined response
        Map<String, Object> combined = new LinkedHashMap<>(workResponse);
        combined.put("report", reportResponse != null ? reportResponse :
                Map.of("info", "Analysis service unavailable. Report will be generated later."));

        return ResponseEntity.status(HttpStatus.CREATED).body(combined);
    }

    @GetMapping("/works")
    @Operation(summary = "List all submitted works")
    public ResponseEntity<Object> getAllWorks(
            @RequestParam(required = false) String studentName) {
        try {
            return ResponseEntity.ok(storingClient.getAllWorks(studentName));
        } catch (Exception e) {
            log.error("File storing service unavailable: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "File storing service is currently unavailable.");
        }
    }

    @GetMapping("/works/{workId}")
    @Operation(summary = "Get work metadata by ID")
    public ResponseEntity<Object> getWork(@PathVariable Long workId) {
        try {
            return ResponseEntity.ok(storingClient.getWork(workId));
        } catch (Exception e) {
            log.error("Could not fetch work {}: {}", workId, e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "File storing service is currently unavailable.");
        }
    }

    @GetMapping("/works/{workId}/reports")
    @Operation(summary = "Get all analysis reports for a work (teacher view)")
    public ResponseEntity<Object> getReportsForWork(@PathVariable Long workId) {
        try {
            return ResponseEntity.ok(analysisClient.getReportsForWork(workId));
        } catch (Exception e) {
            log.error("Analysis service unavailable: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "File analysis service is currently unavailable.");
        }
    }

    @GetMapping("/works/{workId}/reports/latest")
    @Operation(summary = "Get latest report for a work")
    public ResponseEntity<Object> getLatestReport(@PathVariable Long workId) {
        try {
            return ResponseEntity.ok(analysisClient.getLatestReport(workId));
        } catch (Exception e) {
            log.error("Analysis service error: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "File analysis service is currently unavailable.");
        }
    }

    @GetMapping("/reports")
    @Operation(summary = "Get all reports (teacher analytics dashboard)")
    public ResponseEntity<Object> getAllReports() {
        try {
            return ResponseEntity.ok(analysisClient.getAllReports());
        } catch (Exception e) {
            log.error("Analysis service unavailable: {}", e.getMessage());
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "File analysis service is currently unavailable.");
        }
    }

    @GetMapping("/health")
    @Operation(summary = "Aggregated health of all downstream services")
    public ResponseEntity<Map<String, Object>> aggregateHealth() {
        boolean storingUp = storingClient.isHealthy();
        boolean analysisUp = analysisClient.isHealthy();

        Map<String, Object> health = new LinkedHashMap<>();
        health.put("gateway", "UP");
        health.put("file-storing-service", storingUp ? "UP" : "DOWN");
        health.put("file-analysis-service", analysisUp ? "UP" : "DOWN");
        health.put("overall", (storingUp && analysisUp) ? "UP" : "DEGRADED");

        HttpStatus status = (storingUp && analysisUp) ? HttpStatus.OK : HttpStatus.MULTI_STATUS;
        return ResponseEntity.status(status).body(health);
    }

    private Long getLong(Map<String, Object> map, String key) {
        Object val = map.get(key);
        if (val instanceof Number n) return n.longValue();
        return null;
    }
}
