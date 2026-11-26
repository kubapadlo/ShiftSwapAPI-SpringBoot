package com.shiftswap.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "reports")
public class Report {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String month;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReportStatus status;

    @Column(name = "file_key")
    private String fileKey;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Report() {
    }

    public Report(String month, LocalDateTime createdAt) {
        this.month = month;
        this.status = ReportStatus.PENDING;
        this.createdAt = createdAt;
    }

    public void markDone(String fileKey) {
        this.status = ReportStatus.DONE;
        this.fileKey = fileKey;
    }

    public void markFailed() {
        this.status = ReportStatus.FAILED;
    }

    public Long getId() {
        return id;
    }

    public String getMonth() {
        return month;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public String getFileKey() {
        return fileKey;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
