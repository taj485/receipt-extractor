package com.expensetracker.receiptanalyser.messaging;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload of receipt.extraction.requested, published by the .NET API.
 *
 * <p>{@code imageUrl} is a short-lived, read-only Azure SAS link scoped to one blob — that is why
 * this service needs no storage credentials and no Azure SDK.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ReceiptExtractionRequest(
        UUID jobId,
        String imageUrl,
        String contentType,
        Instant requestedAtUtc) {
}
