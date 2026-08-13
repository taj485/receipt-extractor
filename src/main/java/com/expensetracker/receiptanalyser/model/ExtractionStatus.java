package com.expensetracker.receiptanalyser.model;

/**
 * Serialised to the .NET side, which parses it into ReceiptExtractionStatus. Kept in the same
 * PascalCase spelling so the parse is exact rather than case-insensitive luck.
 */
public enum ExtractionStatus {
    Pending,
    Processing,
    Completed,
    Failed;

    public boolean isTerminal() {
        return this == Completed || this == Failed;
    }
}
