package com.expensetracker.receiptanalyser.exception;

import java.util.UUID;

public class JobNotFoundException extends RuntimeException {

    public JobNotFoundException(UUID jobId) {
        super("Extraction job " + jobId + " was not found.");
    }
}
