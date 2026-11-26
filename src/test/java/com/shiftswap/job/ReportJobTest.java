package com.shiftswap.job;

import com.shiftswap.dto.EmployeeHours;
import com.shiftswap.entity.Report;
import com.shiftswap.entity.ReportStatus;
import com.shiftswap.repository.ReportRepository;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.service.StorageService;
import org.jobrunr.jobs.context.JobContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportJobTest {

    @Mock
    private ReportRepository reportRepository;

    @Mock
    private ShiftRepository shiftRepository;

    @Mock
    private StorageService storageService;

    @Mock
    private JobContext jobContext;

    private ReportJob reportJob;
    private Report report;

    @BeforeEach
    void setUp() {
        reportJob = new ReportJob(reportRepository, shiftRepository, storageService);
        report = new Report("2026-11", LocalDateTime.of(2026, 11, 26, 12, 0));
        ReflectionTestUtils.setField(report, "id", 7L);
    }

    @Test
    void uploadsCsvWithHoursSummedByDatabase() {
        when(reportRepository.findById(7L)).thenReturn(Optional.of(report));
        when(shiftRepository.sumMinutesByEmployee(
                LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 11, 30, 23, 59, 59, 999_999_999)))
                .thenReturn(List.of(new EmployeeHours("Anna", "anna@test.dev", 450)));

        reportJob.generate(7L, jobContext);

        byte[] expected = "name,email,hours\nAnna,anna@test.dev,7.5\n".getBytes(StandardCharsets.UTF_8);
        verify(storageService).upload(eq("reports/7.csv"), eq(expected), eq("text/csv"));
        assertEquals(ReportStatus.DONE, report.getStatus());
        assertEquals("reports/7.csv", report.getFileKey());
        verify(reportRepository).save(report);
    }

    @Test
    void failedUploadIsRethrownSoJobRunrRetries() {
        when(reportRepository.findById(7L)).thenReturn(Optional.of(report));
        when(jobContext.amountOfFailures()).thenReturn(ReportJob.RETRIES - 1);
        RuntimeException outage = new RuntimeException("R2 unavailable");
        doThrow(outage).when(storageService).upload(anyString(), any(), anyString());

        RuntimeException thrown = assertThrows(RuntimeException.class, () -> reportJob.generate(7L, jobContext));

        assertEquals(outage, thrown);
        assertEquals(ReportStatus.PENDING, report.getStatus());
        verify(reportRepository, never()).save(any());
    }

    @Test
    void lastFailedAttemptMarksReportFailed() {
        when(reportRepository.findById(7L)).thenReturn(Optional.of(report));
        when(jobContext.amountOfFailures()).thenReturn(ReportJob.RETRIES);
        doThrow(new RuntimeException("R2 unavailable")).when(storageService).upload(anyString(), any(), anyString());

        reportJob.generate(7L, jobContext);

        assertEquals(ReportStatus.FAILED, report.getStatus());
        verify(reportRepository).save(report);
    }

    @Test
    void missingReportIsSkippedWithoutRetry() {
        when(reportRepository.findById(7L)).thenReturn(Optional.empty());

        reportJob.generate(7L, jobContext);

        verify(storageService, never()).upload(anyString(), any(), anyString());
        verify(reportRepository, never()).save(any());
    }
}
