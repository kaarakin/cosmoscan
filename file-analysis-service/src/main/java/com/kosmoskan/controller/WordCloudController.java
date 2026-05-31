package com.kosmoskan.controller;

import com.kosmoskan.entity.Report;
import com.kosmoskan.exception.ReportNotFoundException;
import com.kosmoskan.repository.ReportRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.MalformedURLException;
import java.nio.file.Paths;

@RestController
@RequestMapping("/api/wordcloud")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "WordCloud", description = "Word cloud image retrieval")
public class WordCloudController {

    private final ReportRepository reportRepository;

    @GetMapping(value = "/{workId}", produces = MediaType.IMAGE_PNG_VALUE)
    @Operation(summary = "Get word cloud image for a work")
    public ResponseEntity<Resource> getWordCloud(@PathVariable Long workId) throws MalformedURLException {
        Report report = reportRepository.findTopByWorkIdOrderByCreatedAtDesc(workId)
                .orElseThrow(() -> new ReportNotFoundException("No report found for workId: " + workId));

        if (report.getWordCloudPath() == null) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new UrlResource(Paths.get(report.getWordCloudPath()).toUri());
        if (!resource.exists()) {
            log.warn("Word cloud file not found on disk: {}", report.getWordCloudPath());
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(resource);
    }
}
