package com.kosmoskan.service;

import com.kosmoskan.dto.WorkDto;
import com.kosmoskan.entity.Work;
import com.kosmoskan.exception.WorkNotFoundException;
import com.kosmoskan.repository.WorkRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkService {

    private final WorkRepository workRepository;

    @Value("${file.storage.path}")
    private String storagePath;

    @Transactional
    public WorkDto.Response uploadWork(String studentName, MultipartFile file) throws IOException {
        validateInput(studentName, file);

        Path storageDir = Paths.get(storagePath);
        Files.createDirectories(storageDir);

        String originalFilename = file.getOriginalFilename();
        String uniqueFilename = UUID.randomUUID() + "_" + originalFilename;
        Path filePath = storageDir.resolve(uniqueFilename);
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        log.info("Saved file {} for student {}", uniqueFilename, studentName);

        Work work = Work.builder()
                .studentName(studentName.trim())
                .fileName(originalFilename)
                .filePath(filePath.toAbsolutePath().toString())
                .fileSize(file.getSize())
                .mimeType(file.getContentType())
                .uploadedAt(OffsetDateTime.now())
                .status(Work.WorkStatus.UPLOADED)
                .build();

        return WorkDto.Response.from(workRepository.save(work));
    }

    @Transactional(readOnly = true)
    public WorkDto.Response getWork(Long id) {
        return WorkDto.Response.from(findWork(id));
    }

    @Transactional(readOnly = true)
    public List<WorkDto.Response> getAllWorks() {
        return workRepository.findAll().stream()
                .map(WorkDto.Response::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WorkDto.Response> searchByStudentName(String name) {
        return workRepository.findByStudentNameContainingIgnoreCase(name).stream()
                .map(WorkDto.Response::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public Resource downloadFile(Long id) throws MalformedURLException {
        Work work = findWork(id);
        Path filePath = Paths.get(work.getFilePath());
        Resource resource = new UrlResource(filePath.toUri());
        if (!resource.exists()) {
            throw new IllegalStateException("File not found on disk: " + work.getFilePath());
        }
        return resource;
    }

    @Transactional
    public WorkDto.Response updateStatus(Long id, Work.WorkStatus newStatus) {
        Work work = findWork(id);
        work.setStatus(newStatus);
        return WorkDto.Response.from(workRepository.save(work));
    }

    @Transactional
    public void deleteWork(Long id) throws IOException {
        Work work = findWork(id);
        Path filePath = Paths.get(work.getFilePath());
        Files.deleteIfExists(filePath);
        workRepository.delete(work);
        log.info("Deleted work id={}", id);
    }

    private Work findWork(Long id) {
        return workRepository.findById(id)
                .orElseThrow(() -> new WorkNotFoundException(id));
    }

    private void validateInput(String studentName, MultipartFile file) {
        if (studentName == null || studentName.isBlank()) {
            throw new IllegalArgumentException("Student name must not be blank");
        }
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty");
        }
    }
}
