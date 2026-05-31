package com.kosmoskan.service;

import com.kosmoskan.dto.WorkDto;
import com.kosmoskan.entity.Work;
import com.kosmoskan.exception.WorkNotFoundException;
import com.kosmoskan.repository.WorkRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkServiceTest {

    @Mock
    private WorkRepository workRepository;

    @InjectMocks
    private WorkService workService;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(workService, "storagePath", tempDir.toString());
    }

    private Work buildWork(Long id) {
        return Work.builder()
                .id(id)
                .studentName("Иванов Иван")
                .fileName("work.pdf")
                .filePath(tempDir.resolve("work.pdf").toString())
                .fileSize(512L)
                .mimeType("application/pdf")
                .uploadedAt(OffsetDateTime.now())
                .status(Work.WorkStatus.UPLOADED)
                .build();
    }

    @Test
    void uploadWork_validFile_returnsSavedWork() throws IOException {
        MockMultipartFile file = new MockMultipartFile(
                "file", "essay.pdf", "application/pdf", "PDF content".getBytes());
        Work saved = buildWork(1L);
        when(workRepository.save(any(Work.class))).thenReturn(saved);

        WorkDto.Response result = workService.uploadWork("Иванов Иван", file);

        assertThat(result).isNotNull();
        assertThat(result.getStudentName()).isEqualTo("Иванов Иван");
        verify(workRepository).save(any(Work.class));
    }

    @Test
    void uploadWork_blankStudentName_throwsIllegalArgument() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "essay.pdf", "application/pdf", "content".getBytes());

        assertThatThrownBy(() -> workService.uploadWork("  ", file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Student name must not be blank");
    }

    @Test
    void uploadWork_emptyFile_throwsIllegalArgument() {
        MockMultipartFile file = new MockMultipartFile("file", new byte[0]);

        assertThatThrownBy(() -> workService.uploadWork("Иванов Иван", file))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("File must not be empty");
    }

    @Test
    void getWork_existingId_returnsWork() {
        Work work = buildWork(1L);
        when(workRepository.findById(1L)).thenReturn(Optional.of(work));

        WorkDto.Response result = workService.getWork(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getFileName()).isEqualTo("work.pdf");
    }

    @Test
    void getWork_nonExistingId_throwsWorkNotFoundException() {
        when(workRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workService.getWork(99L))
                .isInstanceOf(WorkNotFoundException.class);
    }

    @Test
    void getAllWorks_returnsList() {
        when(workRepository.findAll()).thenReturn(List.of(buildWork(1L), buildWork(2L)));

        List<WorkDto.Response> result = workService.getAllWorks();

        assertThat(result).hasSize(2);
    }

    @Test
    void updateStatus_changesStatus() {
        Work work = buildWork(1L);
        when(workRepository.findById(1L)).thenReturn(Optional.of(work));
        when(workRepository.save(any())).thenReturn(work);

        WorkDto.Response result = workService.updateStatus(1L, Work.WorkStatus.ACCEPTED);

        assertThat(result).isNotNull();
        verify(workRepository).save(work);
    }

    @Test
    void searchByStudentName_delegatesToRepository() {
        when(workRepository.findByStudentNameContainingIgnoreCase("Иванов"))
                .thenReturn(List.of(buildWork(1L)));

        List<WorkDto.Response> result = workService.searchByStudentName("Иванов");

        assertThat(result).hasSize(1);
    }
}
