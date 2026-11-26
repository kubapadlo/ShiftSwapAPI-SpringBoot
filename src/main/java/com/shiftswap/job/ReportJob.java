package com.shiftswap.job;

import com.shiftswap.dto.EmployeeHours;
import com.shiftswap.entity.Report;
import com.shiftswap.repository.ReportRepository;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.service.StorageService;
import org.jobrunr.jobs.annotations.Job;
import org.jobrunr.jobs.context.JobContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;

@Component
public class ReportJob {

    static final int RETRIES = 3;

    private static final Logger log = LoggerFactory.getLogger(ReportJob.class);

    private final ReportRepository reportRepository;
    private final ShiftRepository shiftRepository;
    private final StorageService storageService;

    public ReportJob(ReportRepository reportRepository, ShiftRepository shiftRepository, StorageService storageService) {
        this.reportRepository = reportRepository;
        this.shiftRepository = shiftRepository;
        this.storageService = storageService;
    }

    @Job(retries = RETRIES)
    public void generate(Long reportId, JobContext jobContext) {
        Report report = reportRepository.findById(reportId).orElse(null);
        if (report == null) {
            log.warn("Report {} no longer exists, skipping", reportId);
            return;
        }
        try {
            String fileKey = "reports/" + report.getId() + ".csv";
            storageService.upload(fileKey, buildCsv(YearMonth.parse(report.getMonth())), "text/csv");
            report.markDone(fileKey);
        } catch (RuntimeException e) {
            if (jobContext.amountOfFailures() < RETRIES) {
                throw e; // JobRunr retries the job with exponential backoff
            }
            log.error("Report {} failed after {} retries", reportId, RETRIES, e);
            report.markFailed();
        }
        reportRepository.save(report);
    }

    private byte[] buildCsv(YearMonth month) {
        List<EmployeeHours> rows = shiftRepository.sumMinutesByEmployee(
                month.atDay(1).atStartOfDay(), month.atEndOfMonth().atTime(LocalTime.MAX));

        StringBuilder csv = new StringBuilder("name,email,hours\n");
        for (EmployeeHours row : rows) {
            csv.append(row.name()).append(',')
                    .append(row.email()).append(',')
                    .append(row.hours()).append('\n');
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }
}
