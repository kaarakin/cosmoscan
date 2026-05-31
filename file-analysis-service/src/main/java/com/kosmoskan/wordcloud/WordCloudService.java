package com.kosmoskan.wordcloud;

import com.kennycason.kumo.CollisionMode;
import com.kennycason.kumo.WordCloud;
import com.kennycason.kumo.WordFrequency;
import com.kennycason.kumo.bg.CircleBackground;
import com.kennycason.kumo.font.scale.SqrtFontScalar;
import com.kennycason.kumo.palette.ColorPalette;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
public class WordCloudService {

    private static final Set<String> STOP_WORDS = Set.of(
            "и", "в", "на", "с", "по", "для", "не", "что", "это", "как", "из",
            "а", "но", "или", "то", "же", "от", "до", "при", "за", "к", "о",
            "the", "a", "an", "in", "on", "at", "is", "are", "was", "were",
            "of", "to", "and", "or", "that", "this", "it", "be", "for", "with"
    );

    @Value("${file.report.path}")
    private String reportPath;

    public Optional<String> generateWordCloud(Long workId, String filePath, String extension) {
        try {
            if (filePath == null || filePath.isBlank()) {
                log.info("Skipping word cloud for workId={}: no filePath provided", workId);
                return Optional.empty();
            }
            if (!java.nio.file.Files.exists(java.nio.file.Paths.get(filePath))) {
                log.info("Skipping word cloud for workId={}: file not found at {}", workId, filePath);
                return Optional.empty();
            }
            String text = extractText(filePath, extension);
            if (text == null || text.isBlank()) {
                log.warn("No text extracted from file: {}", filePath);
                return Optional.empty();
            }

            List<WordFrequency> wordFrequencies = computeFrequencies(text);
            if (wordFrequencies.isEmpty()) {
                return Optional.empty();
            }

            Path dir = Paths.get(reportPath);
            Files.createDirectories(dir);
            String outputFile = dir.resolve("wordcloud_" + workId + ".png").toAbsolutePath().toString();

            Dimension dimension = new Dimension(600, 400);
            WordCloud wordCloud = new WordCloud(dimension, CollisionMode.PIXEL_PERFECT);
            wordCloud.setPadding(2);
            wordCloud.setBackground(new CircleBackground(300));
            wordCloud.setColorPalette(new ColorPalette(
                    new Color(0x1a1a2e),
                    new Color(0x16213e),
                    new Color(0x0f3460),
                    new Color(0x533483),
                    new Color(0xe94560)
            ));
            wordCloud.setFontScalar(new SqrtFontScalar(12, 50));
            wordCloud.build(wordFrequencies);
            wordCloud.writeToFile(outputFile);

            log.info("Word cloud generated: {}", outputFile);
            return Optional.of(outputFile);
        } catch (Exception e) {
            log.error("Failed to generate word cloud for workId={}: {}", workId, e.getMessage());
            return Optional.empty();
        }
    }

    private String extractText(String filePath, String extension) throws IOException {
        return switch (extension.toLowerCase()) {
            case "pdf" -> extractFromPdf(filePath);
            case "docx" -> extractFromDocx(filePath);
            case "txt" -> Files.readString(Paths.get(filePath), StandardCharsets.UTF_8);
            default -> null;
        };
    }

    private String extractFromPdf(String filePath) throws IOException {
        try (PDDocument doc = Loader.loadPDF(new File(filePath))) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private String extractFromDocx(String filePath) throws IOException {
        try (XWPFDocument doc = new XWPFDocument(new FileInputStream(filePath))) {
            StringBuilder sb = new StringBuilder();
            doc.getParagraphs().forEach(p -> sb.append(p.getText()).append(" "));
            return sb.toString();
        }
    }

    private List<WordFrequency> computeFrequencies(String text) {
        Map<String, Integer> freq = new HashMap<>();
        String[] words = text.toLowerCase().split("[\\s\\p{Punct}]+");
        for (String word : words) {
            if (word.length() > 2 && !STOP_WORDS.contains(word)) {
                freq.merge(word, 1, Integer::sum);
            }
        }
        return freq.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .limit(100)
                .map(e -> new WordFrequency(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }
}
