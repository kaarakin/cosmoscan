package com.kosmoskan.service;

import com.kosmoskan.config.AnalysisProperties;
import com.kosmoskan.dto.ReportDto;
import com.kosmoskan.entity.Report;
import com.kosmoskan.exception.ReportNotFoundException;
import com.kosmoskan.repository.ReportRepository;
import com.kosmoskan.wordcloud.WordCloudService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalysisService {

    private final ReportRepository reportRepository;
    private final WordCloudService wordCloudService;
    private final FileStoringClient fileStoringClient;
    private final AnalysisProperties analysisProperties;

    @Transactional
    public ReportDto.Response analyseWork(ReportDto.AnalyseRequest request) {
        log.info("Starting analysis for workId={}, file={}", request.getWorkId(), request.getFileName());

        List<String> remarks = new ArrayList<>();

        // Check file format
        String extension = extractExtension(request.getFileName());
        boolean formatOk = analysisProperties.getAllowedExtensions().contains(extension.toLowerCase());
        if (!formatOk) {
            remarks.add("Недопустимый формат файла: '" + extension + "'. Разрешены: pdf, docx, txt.");
        }

        // Check file size
        boolean sizeOk = request.getFileSize() <= analysisProperties.getMaxFileSizeBytes();
        if (!sizeOk) {
            double mb = request.getFileSize() / (1024.0 * 1024.0);
            remarks.add(String.format("Размер файла (%.2f МБ) превышает допустимый предел в 1 МБ.", mb));
        }

        Report.ReportStatus status = (formatOk && sizeOk)
                ? Report.ReportStatus.ACCEPTED
                : Report.ReportStatus.NEEDS_REVISION;

        // Generate word cloud if file is valid and path is provided
        String wordCloudPath = null;
        if (formatOk && request.getFilePath() != null && !request.getFilePath().isBlank()) {
            Optional<String> cloudPath = wordCloudService.generateWordCloud(
                    request.getWorkId(), request.getFilePath(), extension);
            wordCloudPath = cloudPath.orElse(null);
        }

        Report report = Report.builder()
                .workId(request.getWorkId())
                .status(status)
                .fileSizeOk(sizeOk)
                .formatOk(formatOk)
                .fileSizeBytes(request.getFileSize())
                .fileFormat(extension)
                .remarks(remarks.isEmpty() ? "Замечания отсутствуют." : String.join("\n", remarks))
                .wordCloudPath(wordCloudPath)
                .createdAt(OffsetDateTime.now())
                .build();

        Report saved = reportRepository.save(report);

        // Notify file-storing-service about new work status
        try {
            fileStoringClient.updateWorkStatus(request.getWorkId(), status);
        } catch (Exception e) {
            log.warn("Could not update work status in file-storing-service for workId={}: {}",
                    request.getWorkId(), e.getMessage());
        }

        log.info("Analysis complete for workId={}: status={}", request.getWorkId(), status);
        return ReportDto.Response.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ReportDto.Response> getReportsForWork(Long workId) {
        return reportRepository.findByWorkIdOrderByCreatedAtDesc(workId).stream()
                .map(ReportDto.Response::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ReportDto.Response getLatestReportForWork(Long workId) {
        return reportRepository.findTopByWorkIdOrderByCreatedAtDesc(workId)
                .map(ReportDto.Response::from)
                .orElseThrow(() -> new ReportNotFoundException("No reports found for workId: " + workId));
    }

    @Transactional(readOnly = true)
    public ReportDto.Response getReport(Long reportId) {
        return reportRepository.findById(reportId)
                .map(ReportDto.Response::from)
                .orElseThrow(() -> new ReportNotFoundException("Report not found with id: " + reportId));
    }

    @Transactional(readOnly = true)
    public List<ReportDto.Response> getAllReports() {
        return reportRepository.findAll().stream()
                .map(ReportDto.Response::from)
                .toList();
    }

    private String extractExtension(String fileName) {
        if (fileName == null || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1);
    }
}
