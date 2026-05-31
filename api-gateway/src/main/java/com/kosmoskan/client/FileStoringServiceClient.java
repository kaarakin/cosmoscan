package com.kosmoskan.client;

import com.kosmoskan.dto.GatewayDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
public class FileStoringServiceClient {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public FileStoringServiceClient(
            RestTemplate restTemplate,
            @Value("${services.file-storing.url}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.baseUrl = baseUrl;
    }

    public Map<String, Object> uploadWork(String studentName, MultipartFile file) throws IOException {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("studentName", studentName);

        ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
            @Override
            public String getFilename() {
                return file.getOriginalFilename();
            }
        };
        body.add("file", fileResource);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        HttpEntity<MultiValueMap<String, Object>> entity = new HttpEntity<>(body, headers);

        ResponseEntity<Map> response = restTemplate.exchange(
                baseUrl + "/api/works", HttpMethod.POST, entity, Map.class);
        return response.getBody();
    }

    public Map<String, Object> getWork(Long workId) {
        return restTemplate.getForObject(baseUrl + "/api/works/" + workId, Map.class);
    }

    public List<Map<String, Object>> getAllWorks(String studentName) {
        String url = baseUrl + "/api/works";
        if (studentName != null && !studentName.isBlank()) {
            url += "?studentName=" + studentName;
        }
        ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                url, HttpMethod.GET, null,
                new ParameterizedTypeReference<>() {});
        return response.getBody();
    }

    public boolean isHealthy() {
        try {
            ResponseEntity<Map> resp = restTemplate.getForEntity(baseUrl + "/actuator/health", Map.class);
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            log.warn("file-storing-service health check failed: {}", e.getMessage());
            return false;
        }
    }
}
