package com.kosmoskan.dto;

import lombok.*;

import java.time.OffsetDateTime;
import java.util.List;

public class GatewayDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class UploadResponse {
        private Long workId;
        private String studentName;
        private String fileName;
        private Long fileSizeBytes;
        private String mimeType;
        private OffsetDateTime uploadedAt;
        private String workStatus;
        private ReportSummary report;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ReportSummary {
        private Long reportId;
        private String status;
        private Boolean fileSizeOk;
        private Boolean formatOk;
        private String fileSizeMb;
        private String fileFormat;
        private String remarks;
        private boolean wordCloudAvailable;
        private OffsetDateTime createdAt;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ErrorResponse {
        private int status;
        private String error;
        private String message;
        private OffsetDateTime timestamp;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class WorkResponse {
        private Long id;
        private String studentName;
        private String fileName;
        private Long fileSize;
        private String mimeType;
        private OffsetDateTime uploadedAt;
        private String status;
    }
}
