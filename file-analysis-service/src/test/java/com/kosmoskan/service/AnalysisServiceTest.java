package com.kosmoskan.service;

import com.kosmoskan.config.AnalysisProperties;
import com.kosmoskan.dto.ReportDto;
import com.kosmoskan.entity.Report;
import com.kosmoskan.exception.ReportNotFoundException;
import com.kosmoskan.repository.ReportRepository;
import com.kosmoskan.wordcloud.WordCloudService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnalysisServiceTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private WordCloudService wordCloudService;

    @Mock
    private FileStoringClient fileStoringClient;

    private AnalysisService analysisService;

    @BeforeEach
    void setUp() {
        AnalysisProperties props = new AnalysisProperties();
        props.setMaxFileSizeBytes(1_048_576L);
        props.setAllowedExtensions(List.of("pdf", "docx", "txt"));
        analysisService = new AnalysisService(reportRepository, wordCloudService, fileStoringClient, props);
    }

    private Report buildReport(Long id, Long workId, Report.ReportStatus status) {
        return Report.builder()
                .id(id)
                .workId(workId)
                .status(status)
                .fileSizeOk(true)
                .formatOk(true)
                .fileSizeBytes(512L)
                .fileFormat("pdf")
                .remarks("Замечания отсутствуют.")
                .createdAt(OffsetDateTime.now())
                .build();
    }

    @Test
    void analyseWork_validPdf_returnsAccepted() {
        ReportDto.AnalyseRequest request = ReportDto.AnalyseRequest.builder()
                .workId(1L)
                .fileName("essay.pdf")
                .fileSize(512L)
                .filePath("/tmp/essay.pdf")
                .build();

        Report saved = buildReport(1L, 1L, Report.ReportStatus.ACCEPTED);
        when(reportRepository.save(any())).thenReturn(saved);
        when(wordCloudService.generateWordCloud(any(), any(), any())).thenReturn(Optional.empty());
        doNothing().when(fileStoringClient).updateWorkStatus(any(), any());

        ReportDto.Response result = analysisService.analyseWork(request);

        assertThat(result.getStatus()).isEqualTo(Report.ReportStatus.ACCEPTED);
        assertThat(result.getFormatOk()).isTrue();
        assertThat(result.getFileSizeOk()).isTrue();
        verify(reportRepository).save(any());
    }

    @Test
    void analyseWork_zipFile_returnsNeedsRevision() {
        ReportDto.AnalyseRequest request = ReportDto.AnalyseRequest.builder()
                .workId(2L)
                .fileName("archive.zip")
                .fileSize(500L)
                .filePath("/tmp/archive.zip")
                .build();

        when(reportRepository.save(any())).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            r.setId(2L);
            return r;
        });
        doNothing().when(fileStoringClient).updateWorkStatus(any(), any());

        ReportDto.Response result = analysisService.analyseWork(request);

        assertThat(result.getStatus()).isEqualTo(Report.ReportStatus.NEEDS_REVISION);
        assertThat(result.getFormatOk()).isFalse();
    }

    @Test
    void analyseWork_oversizedFile_returnsNeedsRevision() {
        ReportDto.AnalyseRequest request = ReportDto.AnalyseRequest.builder()
                .workId(3L)
                .fileName("huge.pdf")
                .fileSize(2_000_000L)  // 2 MB — exceeds limit
                .filePath("/tmp/huge.pdf")
                .build();

        when(reportRepository.save(any())).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            r.setId(3L);
            return r;
        });
        doNothing().when(fileStoringClient).updateWorkStatus(any(), any());

        ReportDto.Response result = analysisService.analyseWork(request);

        assertThat(result.getStatus()).isEqualTo(Report.ReportStatus.NEEDS_REVISION);
        assertThat(result.getFileSizeOk()).isFalse();
        assertThat(result.getFormatOk()).isTrue();
    }

    @Test
    void analyseWork_fileStoringClientFails_stillSavesReport() {
        ReportDto.AnalyseRequest request = ReportDto.AnalyseRequest.builder()
                .workId(4L)
                .fileName("ok.txt")
                .fileSize(100L)
                .filePath("/tmp/ok.txt")
                .build();

        when(reportRepository.save(any())).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            r.setId(4L);
            return r;
        });
        when(wordCloudService.generateWordCloud(any(), any(), any())).thenReturn(Optional.empty());
        doThrow(new RuntimeException("Network error"))
                .when(fileStoringClient).updateWorkStatus(any(), any());

        // Should NOT throw — analysis result is persisted regardless
        assertThatCode(() -> analysisService.analyseWork(request))
                .doesNotThrowAnyException();

        verify(reportRepository).save(any());
    }

    @Test
    void getReportsForWork_returnsAllReports() {
        when(reportRepository.findByWorkIdOrderByCreatedAtDesc(1L))
                .thenReturn(List.of(
                        buildReport(1L, 1L, Report.ReportStatus.ACCEPTED),
                        buildReport(2L, 1L, Report.ReportStatus.NEEDS_REVISION)
                ));

        List<ReportDto.Response> results = analysisService.getReportsForWork(1L);

        assertThat(results).hasSize(2);
    }

    @Test
    void getLatestReport_noReports_throwsException() {
        when(reportRepository.findTopByWorkIdOrderByCreatedAtDesc(99L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> analysisService.getLatestReportForWork(99L))
                .isInstanceOf(ReportNotFoundException.class);
    }

    @Test
    void getReport_found_returnsResponse() {
        when(reportRepository.findById(1L))
                .thenReturn(Optional.of(buildReport(1L, 1L, Report.ReportStatus.ACCEPTED)));

        ReportDto.Response result = analysisService.getReport(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getReport_notFound_throwsException() {
        when(reportRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> analysisService.getReport(999L))
                .isInstanceOf(ReportNotFoundException.class);
    }

    @Test
    void analyseWork_txtFile_accepted() {
        ReportDto.AnalyseRequest request = ReportDto.AnalyseRequest.builder()
                .workId(5L)
                .fileName("notes.txt")
                .fileSize(1024L)
                .filePath("/tmp/notes.txt")
                .build();

        when(reportRepository.save(any())).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            r.setId(5L);
            return r;
        });
        when(wordCloudService.generateWordCloud(any(), any(), any())).thenReturn(Optional.empty());
        doNothing().when(fileStoringClient).updateWorkStatus(any(), any());

        ReportDto.Response result = analysisService.analyseWork(request);

        assertThat(result.getStatus()).isEqualTo(Report.ReportStatus.ACCEPTED);
        assertThat(result.getFileFormat()).isEqualTo("txt");
    }
}
