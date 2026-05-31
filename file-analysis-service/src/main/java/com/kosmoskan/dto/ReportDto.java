package com.kosmoskan.dto;

import com.kosmoskan.entity.Report;
import lombok.*;

import java.time.OffsetDateTime;

public class ReportDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response {
        private Long id;
        private Long workId;
        private Report.ReportStatus status;
        private Boolean fileSizeOk;
        private Boolean formatOk;
        private Long fileSizeBytes;
        private String fileSizeMb;
        private String fileFormat;
        private String remarks;
        private boolean wordCloudAvailable;
        private OffsetDateTime createdAt;

        public static Response from(Report report) {
            double mb = report.getFileSizeBytes() / (1024.0 * 1024.0);
            return Response.builder()
                    .id(report.getId())
                    .workId(report.getWorkId())
                    .status(report.getStatus())
                    .fileSizeOk(report.getFileSizeOk())
                    .formatOk(report.getFormatOk())
                    .fileSizeBytes(report.getFileSizeBytes())
                    .fileSizeMb(String.format("%.3f MB", mb))
                    .fileFormat(report.getFileFormat())
                    .remarks(report.getRemarks())
                    .wordCloudAvailable(report.getWordCloudPath() != null)
                    .createdAt(report.getCreatedAt())
                    .build();
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AnalyseRequest {
        private Long workId;
        private String filePath;
        private Long fileSize;
        private String fileName;
    }
}
