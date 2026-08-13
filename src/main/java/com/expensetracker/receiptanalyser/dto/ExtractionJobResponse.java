package com.expensetracker.receiptanalyser.dto;

import com.expensetracker.receiptanalyser.model.ExtractionJob;

import java.util.List;
import java.util.UUID;

public record ExtractionJobResponse(
        UUID jobId,
        String status,
        List<ExtractedItemResponse> items,
        String error) {

    public static ExtractionJobResponse from(ExtractionJob job) {
        return new ExtractionJobResponse(
                job.getId(),
                job.getStatus().name(),
                job.getItems().stream().map(ExtractedItemResponse::from).toList(),
                job.getError());
    }
}
