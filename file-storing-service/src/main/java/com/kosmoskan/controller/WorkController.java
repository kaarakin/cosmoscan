package com.kosmoskan.controller;

import com.kosmoskan.dto.WorkDto;
import com.kosmoskan.entity.Work;
import com.kosmoskan.service.WorkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/works")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Works", description = "File storing operations")
public class WorkController {

    private final WorkService workService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload a student work")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<WorkDto.Response> uploadWork(
            @RequestParam("studentName") @Parameter(description = "Full name of student") String studentName,
            @RequestParam("file") @Parameter(description = "The work file (pdf/docx/txt, max 1MB)") MultipartFile file
    ) throws IOException {
        log.info("Uploading work for student: {}", studentName);
        WorkDto.Response response = workService.uploadWork(studentName, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @Operation(summary = "Get all submitted works")
    public List<WorkDto.Response> getAllWorks(
            @RequestParam(required = false) String studentName
    ) {
        if (studentName != null && !studentName.isBlank()) {
            return workService.searchByStudentName(studentName);
        }
        return workService.getAllWorks();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get work metadata by ID")
    public WorkDto.Response getWork(@PathVariable Long id) {
        return workService.getWork(id);
    }

    @GetMapping("/{id}/download")
    @Operation(summary = "Download the actual work file")
    public ResponseEntity<Resource> downloadFile(@PathVariable Long id) throws IOException {
        Resource resource = workService.downloadFile(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Update work status (internal use by analysis service)")
    public WorkDto.Response updateStatus(
            @PathVariable Long id,
            @RequestBody WorkDto.StatusUpdate statusUpdate
    ) {
        return workService.updateStatus(id, statusUpdate.getStatus());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a work")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteWork(@PathVariable Long id) throws IOException {
        workService.deleteWork(id);
    }
}
