package com.expensetracker.receiptanalyser.service;

import com.expensetracker.receiptanalyser.exception.ExtractionFailedException;
import com.expensetracker.receiptanalyser.messaging.ReceiptExtractionCompletedProducer;
import com.expensetracker.receiptanalyser.messaging.ReceiptExtractionRequest;
import com.expensetracker.receiptanalyser.model.ExtractionItem;
import com.expensetracker.receiptanalyser.model.ExtractionJob;
import com.expensetracker.receiptanalyser.repository.ExtractionJobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class ExtractionService {

    private static final Logger log = LoggerFactory.getLogger(ExtractionService.class);

    private final ExtractionJobRepository repository;
    private final ReceiptImageFetcher imageFetcher;
    private final GeminiReceiptExtractionService gemini;
    private final ReceiptExtractionCompletedProducer completedProducer;

    public ExtractionService(ExtractionJobRepository repository,
                             ReceiptImageFetcher imageFetcher,
                             GeminiReceiptExtractionService gemini,
                             ReceiptExtractionCompletedProducer completedProducer) {
        this.repository = repository;
        this.imageFetcher = imageFetcher;
        this.gemini = gemini;
        this.completedProducer = completedProducer;
    }

    /**
     * Runs one extraction end to end.
     *
     * <p>Never throws. Kafka delivery is at-least-once and a rethrow would redeliver the same bad
     * image forever, blocking the partition behind it. Failures are recorded on the job instead, and
     * the completion event is published either way so the waiting client always gets an answer.
     */
    public void process(ReceiptExtractionRequest request) {
        Optional<ExtractionJob> existing = repository.findById(request.jobId());

        if (existing.isPresent() && existing.get().getStatus().isTerminal()) {
            log.info("Ignoring redelivery of already-finished job {}", request.jobId());
            return;
        }

        ExtractionJob job = existing.orElseGet(() -> ExtractionJob.pending(request.jobId()));
        job.markProcessing();
        job = repository.save(job);

        try {
            byte[] image = imageFetcher.fetch(request.imageUrl());
            List<ExtractionItem> items = gemini.extract(image, request.contentType());

            job.markCompleted(items);
            log.info("Extracted {} item(s) for job {}", items.size(), job.getId());
        } catch (ExtractionFailedException e) {
            // Expected, user-actionable failure — the message is safe to show on the upload screen.
            job.markFailed(e.getMessage());
            log.warn("Extraction failed for job {}: {}", job.getId(), e.getMessage());
        } catch (Exception e) {
            job.markFailed("Something went wrong while reading this receipt. Please try again.");
            log.error("Unexpected error extracting job {}", job.getId(), e);
        }

        ExtractionJob saved = repository.save(job);

        // Published after the row is committed, so the API's follow-up GET cannot outrun the write.
        completedProducer.publish(saved.getId(), saved.getStatus());
    }
}
