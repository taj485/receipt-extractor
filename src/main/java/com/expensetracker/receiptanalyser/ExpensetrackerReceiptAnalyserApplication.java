package com.expensetracker.receiptanalyser;

import com.expensetracker.receiptanalyser.config.GeminiProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(GeminiProperties.class)
public class ExpensetrackerReceiptAnalyserApplication {

    public static void main(String[] args) {
        SpringApplication.run(ExpensetrackerReceiptAnalyserApplication.class, args);
    }

}
