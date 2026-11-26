package com.shiftswap.service;

import com.shiftswap.dto.ReportResponse;
import com.shiftswap.entity.Report;
import com.shiftswap.entity.ReportStatus;
import com.shiftswap.exception.NotFoundException;
import com.shiftswap.job.ReportJob;
import com.shiftswap.repository.ReportRepository;
import org.jobrunr.jobs.context.JobContext;
import org.jobrunr.scheduling.BackgroundJob;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;

@Service
public class ReportService {

    private final ReportRepository reportRepository;
    private final ReportJob reportJob;
    private final StorageService storageService;

    public ReportService(ReportRepository reportRepository, ReportJob reportJob, StorageService storageService) {
        this.reportRepository = reportRepository;
        this.reportJob = reportJob;
        this.storageService = storageService;
    }

    public ReportResponse createReport(YearMonth month) {
        Report report = reportRepository.save(new Report(month.toString(), LocalDateTime.now()));
        Long reportId = report.getId();
        // ------background-job------
        BackgroundJob.enqueue(() -> reportJob.generate(reportId, JobContext.Null));
        return toResponse(report);
    }

    public ReportResponse getReport(Long id) {
        Report report = reportRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Report not found"));
        return toResponse(report);
    }

    private ReportResponse toResponse(Report report) {
        String downloadUrl = null;
        if (report.getStatus() == ReportStatus.DONE) {
            downloadUrl = storageService.generateDownloadUrl(report.getFileKey());
        }
        return new ReportResponse(report.getId(), report.getMonth(), report.getStatus(), downloadUrl,
                report.getCreatedAt());
    }
}
