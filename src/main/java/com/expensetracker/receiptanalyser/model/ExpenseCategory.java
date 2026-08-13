package com.expensetracker.receiptanalyser.model;

import java.util.Arrays;
import java.util.Optional;

/**
 * Mirrors ExpenseTracker.Domain/Enums/ExpenseCategory.cs. These names travel back to the .NET API as
 * strings and are parsed straight into that enum, so they must stay byte-identical on both sides.
 */
public enum ExpenseCategory {
    Food,
    Transport,
    Utilities,
    Entertainment,
    Health;

    public static Optional<ExpenseCategory> parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }

        return Arrays.stream(values())
                .filter(c -> c.name().equalsIgnoreCase(raw.trim()))
                .findFirst();
    }
}
