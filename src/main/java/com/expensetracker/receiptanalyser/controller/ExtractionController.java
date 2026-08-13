package com.expensetracker.receiptanalyser.controller;

import com.expensetracker.receiptanalyser.dto.ExtractionJobResponse;
import com.expensetracker.receiptanalyser.exception.JobNotFoundException;
import com.expensetracker.receiptanalyser.repository.ExtractionJobRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/**
 * Read side of the analyser. Called by the .NET API with an Auth0 machine-to-machine token, both for
 * the SignalR push and for the client's fallback poll.
 */
@RestController
@RequestMapping("/api/extractions")
public class ExtractionController {

    private final ExtractionJobRepository repository;

    public ExtractionController(ExtractionJobRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{jobId}")
    public ExtractionJobResponse get(@PathVariable UUID jobId) {
        return repository.findById(jobId)
                .map(ExtractionJobResponse::from)
                .orElseThrow(() -> new JobNotFoundException(jobId));
    }
}
