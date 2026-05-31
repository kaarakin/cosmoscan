package com.kosmoskan.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.OffsetDateTime;

@Entity
@Table(name = "reports")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "work_id", nullable = false)
    private Long workId;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private ReportStatus status;

    @Column(name = "file_size_ok", nullable = false)
    private Boolean fileSizeOk;

    @Column(name = "format_ok", nullable = false)
    private Boolean formatOk;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "file_format")
    private String fileFormat;

    @Column(name = "remarks", columnDefinition = "TEXT")
    private String remarks;

    @Column(name = "word_cloud_path")
    private String wordCloudPath;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public enum ReportStatus {
        ACCEPTED, NEEDS_REVISION
    }
}
