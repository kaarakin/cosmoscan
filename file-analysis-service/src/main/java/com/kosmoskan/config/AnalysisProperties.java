package com.kosmoskan.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "analysis")
@Getter
@Setter
public class AnalysisProperties {
    private long maxFileSizeBytes = 1_048_576L;
    private List<String> allowedExtensions = List.of("pdf", "docx", "txt");
}
