package com.expensetracker.receiptanalyser.messaging;

import com.expensetracker.receiptanalyser.config.KafkaTopicConfig;
import com.expensetracker.receiptanalyser.service.ExtractionService;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ReceiptExtractionListener {

    private static final Logger log = LoggerFactory.getLogger(ReceiptExtractionListener.class);

    private final ObjectMapper objectMapper;
    private final ExtractionService extractionService;

    public ReceiptExtractionListener(ObjectMapper objectMapper, ExtractionService extractionService) {
        this.objectMapper = objectMapper;
        this.extractionService = extractionService;
    }

    @KafkaListener(topics = KafkaTopicConfig.EXTRACTION_REQUESTED_TOPIC, groupId = "receipt-analyser")
    public void onMessage(String payload) {
        ReceiptExtractionRequest request;

        try {
            request = objectMapper.readValue(payload, ReceiptExtractionRequest.class);
        } catch (Exception e) {
            // Unreadable message: log and commit the offset. Retrying cannot help and would wedge
            // the partition behind a permanently poisonous record.
            log.error("Discarding unreadable extraction request: {}", payload, e);
            return;
        }

        if (request.jobId() == null || request.imageUrl() == null || request.imageUrl().isBlank()) {
            log.error("Discarding extraction request with missing jobId or imageUrl: {}", payload);
            return;
        }

        extractionService.process(request);
    }
}
