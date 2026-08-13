package com.expensetracker.receiptanalyser.messaging;

import java.time.Instant;
import java.util.UUID;

/**
 * Payload of receipt.extraction.completed. Deliberately carries no items — the .NET API fetches
 * those over HTTP so its SignalR push and its fallback poll share one materialisation path.
 */
public record ReceiptExtractionCompleted(
        UUID jobId,
        String status,
        Instant completedAtUtc) {
}
