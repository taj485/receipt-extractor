package com.expensetracker.receiptanalyser.messaging;

import com.expensetracker.receiptanalyser.config.KafkaTopicConfig;
import com.expensetracker.receiptanalyser.model.ExtractionStatus;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class ReceiptExtractionCompletedProducer {

    private static final Logger log = LoggerFactory.getLogger(ReceiptExtractionCompletedProducer.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public ReceiptExtractionCompletedProducer(KafkaTemplate<String, String> kafkaTemplate, ObjectMapper objectMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    public void publish(UUID jobId, ExtractionStatus status) {
        var event = new ReceiptExtractionCompleted(jobId, status.name(), Instant.now());

        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(KafkaTopicConfig.EXTRACTION_COMPLETED_TOPIC, jobId.toString(), payload);
        } catch (Exception e) {
            // The job itself is already saved; a lost notification only means the client waits for
            // its fallback poll instead of getting a push.
            log.error("Failed to publish completion event for job {}", jobId, e);
        }
    }
}
