package com.expensetracker.receiptanalyser.exception;

/**
 * A failure with a message safe to show the end user. Anything thrown as this type is persisted onto
 * the job and travels back through the API to the upload screen.
 */
public class ExtractionFailedException extends RuntimeException {

    public ExtractionFailedException(String message) {
        super(message);
    }

    public ExtractionFailedException(String message, Throwable cause) {
        super(message, cause);
    }
}
