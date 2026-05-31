package com.kosmoskan.controller;

import com.kosmoskan.entity.Work;
import com.kosmoskan.repository.WorkRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WorkControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private WorkRepository workRepository;

    @AfterEach
    void cleanup() {
        workRepository.deleteAll();
    }

    @Test
    void uploadWork_validRequest_returns201() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "PDF content here".getBytes());

        mockMvc.perform(multipart("/api/works")
                        .file(file)
                        .param("studentName", "Петров Пётр"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.studentName").value("Петров Пётр"))
                .andExpect(jsonPath("$.fileName").value("report.pdf"))
                .andExpect(jsonPath("$.status").value("UPLOADED"));
    }

    @Test
    void uploadWork_emptyStudentName_returns400() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "content".getBytes());

        mockMvc.perform(multipart("/api/works")
                        .file(file)
                        .param("studentName", ""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getWork_existing_returns200() throws Exception {
        Work work = workRepository.save(Work.builder()
                .studentName("Сидоров Сидор")
                .fileName("hw.txt")
                .filePath("/tmp/hw.txt")
                .fileSize(100L)
                .mimeType("text/plain")
                .uploadedAt(OffsetDateTime.now())
                .status(Work.WorkStatus.UPLOADED)
                .build());

        mockMvc.perform(get("/api/works/" + work.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(work.getId()))
                .andExpect(jsonPath("$.studentName").value("Сидоров Сидор"));
    }

    @Test
    void getWork_nonExisting_returns404() throws Exception {
        mockMvc.perform(get("/api/works/99999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getAllWorks_returnsListWithUploadedWork() throws Exception {
        workRepository.save(Work.builder()
                .studentName("Кузнецов Кузьма")
                .fileName("lab.docx")
                .filePath("/tmp/lab.docx")
                .fileSize(200L)
                .mimeType("application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                .uploadedAt(OffsetDateTime.now())
                .status(Work.WorkStatus.UPLOADED)
                .build());

        mockMvc.perform(get("/api/works"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void deleteWork_existing_returns204() throws Exception {
        Work work = workRepository.save(Work.builder()
                .studentName("Удаляемый Студент")
                .fileName("delete.txt")
                .filePath("/tmp/nonexistent_delete.txt")
                .fileSize(50L)
                .mimeType("text/plain")
                .uploadedAt(OffsetDateTime.now())
                .status(Work.WorkStatus.UPLOADED)
                .build());

        mockMvc.perform(delete("/api/works/" + work.getId()))
                .andExpect(status().isNoContent());
    }
}
