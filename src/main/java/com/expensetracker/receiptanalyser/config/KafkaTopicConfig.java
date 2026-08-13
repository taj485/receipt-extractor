package com.expensetracker.receiptanalyser.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaTopicConfig {

    public static final String EXTRACTION_REQUESTED_TOPIC = "receipt.extraction.requested";
    public static final String EXTRACTION_COMPLETED_TOPIC = "receipt.extraction.completed";

    /**
     * Messages carry a SAS URL rather than image bytes, so both topics stay well under the 1 MB
     * default and need no size tuning.
     */
    @Bean
    NewTopic extractionRequestedTopic() {
        return TopicBuilder.name(EXTRACTION_REQUESTED_TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    NewTopic extractionCompletedTopic() {
        return TopicBuilder.name(EXTRACTION_COMPLETED_TOPIC).partitions(1).replicas(1).build();
    }
}
