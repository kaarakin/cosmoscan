package com.kosmoskan.dto;

import com.kosmoskan.entity.Work;
import lombok.*;

import java.time.OffsetDateTime;

public class WorkDto {

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Response {
        private Long id;
        private String studentName;
        private String fileName;
        private Long fileSize;
        private String mimeType;
        private OffsetDateTime uploadedAt;
        private Work.WorkStatus status;

        public static Response from(Work work) {
            return Response.builder()
                    .id(work.getId())
                    .studentName(work.getStudentName())
                    .fileName(work.getFileName())
                    .fileSize(work.getFileSize())
                    .mimeType(work.getMimeType())
                    .uploadedAt(work.getUploadedAt())
                    .status(work.getStatus())
                    .build();
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StatusUpdate {
        private Work.WorkStatus status;
    }
}
