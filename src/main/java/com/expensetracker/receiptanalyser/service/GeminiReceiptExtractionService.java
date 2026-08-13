package com.expensetracker.receiptanalyser.service;

import com.expensetracker.receiptanalyser.config.GeminiProperties;
import com.expensetracker.receiptanalyser.exception.ExtractionFailedException;
import com.expensetracker.receiptanalyser.model.ExpenseCategory;
import com.expensetracker.receiptanalyser.model.ExtractionItem;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.CountTokensResponse;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import com.google.genai.types.Schema;
import com.google.genai.types.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Ported from the .NET GeminiReceiptExtractionService that used to run inside the API. The prompt,
 * response schema and post-processing rules are kept identical so extraction results do not change
 * shape now that the work moved services.
 */
@Service
public class GeminiReceiptExtractionService {

    private static final Logger log = LoggerFactory.getLogger(GeminiReceiptExtractionService.class);

    private static final String PROMPT_TEXT =
            "You are analyzing a photo of a purchase receipt. Extract every purchased line item. "
                    + "For each item, report its unit price (not the line total for that item), its category, "
                    + "a short description, the purchase date if visible on the receipt, and the quantity purchased. "
                    + "Also identify the shop or merchant name printed on the receipt (e.g. the store name at the top), "
                    + "and repeat that exact same merchant name on every single extracted item — all items come from the same receipt.";

    private static final List<String> ALLOWED_CATEGORIES =
            Arrays.stream(ExpenseCategory.values()).map(Enum::name).collect(Collectors.toList());

    private final GeminiProperties properties;
    private final ObjectMapper objectMapper;

    public GeminiReceiptExtractionService(GeminiProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public List<ExtractionItem> extract(byte[] imageBytes, String contentType) {
        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new IllegalStateException("Gemini API key is not configured.");
        }

        Client client = Client.builder().apiKey(properties.getApiKey()).build();

        Content content = Content.fromParts(
                Part.fromText(PROMPT_TEXT),
                Part.fromBytes(imageBytes, contentType));

        CountTokensResponse tokenCount =
                client.models.countTokens(properties.getModel(), ImmutableList.of(content), null);
        if (tokenCount.totalTokens().orElse(0) > properties.getMaxInputTokens()) {
            throw new ExtractionFailedException(
                    "This receipt is too large or complex to process (exceeds the "
                            + properties.getMaxInputTokens() + "-token input limit). Try a clearer or simpler photo.");
        }

        GenerateContentConfig config = GenerateContentConfig.builder()
                .responseMimeType("application/json")
                .responseSchema(buildResponseSchema())
                .maxOutputTokens(properties.getMaxOutputTokens())
                .build();

        GenerateContentResponse response = client.models.generateContent(properties.getModel(), content, config);

        boolean truncated = response.candidates().stream()
                .flatMap(List::stream)
                .findFirst()
                .flatMap(c -> c.finishReason())
                .map(reason -> "MAX_TOKENS".equalsIgnoreCase(reason.toString()))
                .orElse(false);

        if (truncated) {
            throw new ExtractionFailedException(
                    "The extracted receipt data exceeded the " + properties.getMaxOutputTokens()
                            + "-token output limit. Try a receipt with fewer line items.");
        }

        String text = response.text();
        if (text == null || text.isBlank()) {
            return List.of();
        }

        List<RawReceiptItem> rawItems;
        try {
            rawItems = objectMapper.readValue(text, new TypeReference<List<RawReceiptItem>>() {
            });
        } catch (Exception e) {
            log.warn("Gemini returned unparseable JSON for a receipt", e);
            throw new ExtractionFailedException(
                    "Couldn't understand the receipt data returned by the AI model. It may have been truncated by the token limit — try a simpler photo.");
        }

        if (rawItems == null) {
            return List.of();
        }

        LocalDate today = LocalDate.now();
        List<ExtractionItem> results = new ArrayList<>();

        for (RawReceiptItem raw : rawItems) {
            if (raw.amount == null || raw.amount.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            Optional<ExpenseCategory> category = ExpenseCategory.parse(raw.category);
            if (category.isEmpty()) {
                continue;
            }

            LocalDate date = parseDate(raw.date, today);
            int quantity = raw.quantity < 1 ? 1 : raw.quantity;
            String merchant = (raw.merchant == null || raw.merchant.isBlank()) ? null : toTitleCase(raw.merchant);

            results.add(new ExtractionItem(raw.amount, category.get(), toTitleCase(raw.description), date, quantity, merchant));
        }

        return results;
    }

    /** Falls back to today for a missing, unparseable, or future date, matching the old .NET rule. */
    private static LocalDate parseDate(String raw, LocalDate today) {
        if (raw == null || raw.isBlank()) {
            return today;
        }

        try {
            LocalDate parsed = LocalDate.parse(raw.trim());
            return parsed.isAfter(today) ? today : parsed;
        } catch (Exception e) {
            return today;
        }
    }

    private static String toTitleCase(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        String lower = value.trim().toLowerCase(Locale.ROOT);
        StringBuilder builder = new StringBuilder(lower.length());
        boolean startOfWord = true;

        for (char c : lower.toCharArray()) {
            if (Character.isWhitespace(c)) {
                startOfWord = true;
                builder.append(c);
            } else if (startOfWord) {
                builder.append(Character.toUpperCase(c));
                startOfWord = false;
            } else {
                builder.append(c);
            }
        }

        return builder.toString();
    }

    /** Mirrors the response schema the .NET implementation used, field for field. */
    private static Schema buildResponseSchema() {
        Schema item = Schema.builder()
                .type(Type.Known.OBJECT)
                .properties(ImmutableMap.of(
                        "amount", Schema.builder()
                                .type(Type.Known.NUMBER)
                                .description("Unit price of the item, not the line total.")
                                .build(),
                        "category", Schema.builder()
                                .type(Type.Known.STRING)
                                .enum_(ALLOWED_CATEGORIES)
                                .build(),
                        "description", Schema.builder()
                                .type(Type.Known.STRING)
                                .build(),
                        "date", Schema.builder()
                                .type(Type.Known.STRING)
                                .format("date")
                                .description("Purchase date in YYYY-MM-DD format, if visible on the receipt.")
                                .build(),
                        "quantity", Schema.builder()
                                .type(Type.Known.INTEGER)
                                .build(),
                        "merchant", Schema.builder()
                                .type(Type.Known.STRING)
                                .description("The shop or merchant name printed on the receipt. Use the exact same value for every item on this receipt.")
                                .build()))
                .required(ImmutableList.of("amount", "category", "description", "date", "quantity", "merchant"))
                .build();

        return Schema.builder()
                .type(Type.Known.ARRAY)
                .items(item)
                .build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private static class RawReceiptItem {
        public BigDecimal amount;
        public String category;
        public String description;
        public String date;
        public int quantity;
        public String merchant;
    }
}
