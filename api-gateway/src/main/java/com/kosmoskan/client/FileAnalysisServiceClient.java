package com.kosmoskan.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class FileAnalysisServiceClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public FileAnalysisServiceClient(
            RestTemplate restTemplate,
            @Value("${services.file-analysis.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public Map<String, Object> triggerAnalysis(Long workId, String filePath,
                                                Long fileSize, String fileName) {
        Map<String, Object> body = Map.of(
                "workId", workId,
                "filePath", filePath != null ? filePath : "",
                "fileSize", fileSize,
                "fileName", fileName
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl + "/api/analyse", HttpMethod.POST, entity, Map.class);
        return response.getBody();
    }

    public List<Map<String, Object>> getReportsForWork(Long workId) {
        ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                baseUrl + "/api/works/" + workId + "/reports",
                HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {});
        return response.getBody();
    }

    public Map<String, Object> getLatestReport(Long workId) {
        return restTemplate.getForObject(
                baseUrl + "/api/works/" + workId + "/reports/latest", Map.class);
    }

    public List<Map<String, Object>> getAllReports() {
        ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                baseUrl + "/api/reports",
                HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {});
        return response.getBody();
    }

    public boolean isHealthy() {
        try {
            ResponseEntity<Map> resp = restTemplate.getForEntity(baseUrl + "/actuator/health", Map.class);
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.warn("file-analysis-service health check failed: {}", e.getMessage());
            return false;
        }
    }
}
