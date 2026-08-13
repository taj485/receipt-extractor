package com.expensetracker.receiptanalyser.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "extraction_jobs")
public class ExtractionJob {

    @Id
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ExtractionStatus status;

    @Column(length = 1000)
    private String error;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant completedAt;

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "job_id", nullable = false)
    private List<ExtractionItem> items = new ArrayList<>();

    protected ExtractionJob() {
    }

    public static ExtractionJob pending(UUID id) {
        ExtractionJob job = new ExtractionJob();
        job.id = id;
        job.status = ExtractionStatus.Pending;
        job.createdAt = Instant.now();
        return job;
    }

    public void markProcessing() {
        this.status = ExtractionStatus.Processing;
    }

    public void markCompleted(List<ExtractionItem> extracted) {
        this.items.clear();
        this.items.addAll(extracted);
        this.status = ExtractionStatus.Completed;
        this.error = null;
        this.completedAt = Instant.now();
    }

    public void markFailed(String reason) {
        this.items.clear();
        this.status = ExtractionStatus.Failed;
        // Column is capped at 1000; a runaway stack trace must not break the write.
        this.error = reason == null ? "Extraction failed." : reason.substring(0, Math.min(reason.length(), 1000));
        this.completedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public ExtractionStatus getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public List<ExtractionItem> getItems() {
        return Collections.unmodifiableList(items);
    }
}
