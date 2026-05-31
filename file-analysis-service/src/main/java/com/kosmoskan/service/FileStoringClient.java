package com.kosmoskan.service;

import com.kosmoskan.entity.Report;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

@Component
@Slf4j
public class FileStoringClient {

    private final RestTemplate restTemplate;
    private final String fileStoringServiceUrl;

    public FileStoringClient(
            RestTemplate restTemplate,
            @Value("${file.storing.service.url}") String fileStoringServiceUrl) {
        this.restTemplate = restTemplate;
        this.fileStoringServiceUrl = fileStoringServiceUrl;
    }

    public void updateWorkStatus(Long workId, Report.ReportStatus reportStatus) {
        String workStatus = switch (reportStatus) {
            case ACCEPTED -> "ACCEPTED";
            case NEEDS_REVISION -> "NEEDS_REVISION";
        };

        String url = fileStoringServiceUrl + "/api/works/" + workId + "/status";
        Map<String, String> body = Map.of("status", workStatus);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, String>> entity = new HttpEntity<>(body, headers);

        try {
            restTemplate.exchange(url, HttpMethod.PATCH, entity, Void.class);
            log.info("Updated work {} status to {}", workId, workStatus);
        } catch (Exception e) {
            // Non-fatal: work is already saved and report is created.
            // Log the error but do NOT rethrow — analysis result must not fail.
            log.warn("Could not update work {} status in file-storing-service: {}", workId, e.getMessage());
        }
    }
}
