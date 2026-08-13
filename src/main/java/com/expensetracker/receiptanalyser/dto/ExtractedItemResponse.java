package com.expensetracker.receiptanalyser.dto;

import com.expensetracker.receiptanalyser.model.ExtractionItem;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExtractedItemResponse(
        BigDecimal amount,
        String category,
        String description,
        LocalDate date,
        int quantity,
        String merchant) {

    public static ExtractedItemResponse from(ExtractionItem item) {
        return new ExtractedItemResponse(
                item.getAmount(),
                item.getCategory().name(),
                item.getDescription(),
                item.getDate(),
                item.getQuantity(),
                item.getMerchant());
    }
}
