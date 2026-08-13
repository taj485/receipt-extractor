package com.expensetracker.receiptanalyser.service;

import com.expensetracker.receiptanalyser.exception.ExtractionFailedException;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.time.Duration;

/**
 * Downloads a receipt image from the short-lived SAS URL carried on the Kafka message.
 */
@Component
public class ReceiptImageFetcher {

    /** Guard against a hostile or wrong URL streaming unbounded data into heap. */
    private static final int MAX_IMAGE_BYTES = 12 * 1024 * 1024;

    private final RestClient restClient;

    public ReceiptImageFetcher() {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        // Generous: this is a blob download over the public internet, not a local call.
        factory.setReadTimeout(Duration.ofSeconds(30));

        this.restClient = RestClient.builder().requestFactory(factory).build();
    }

    public byte[] fetch(String imageUrl) {
        byte[] bytes;

        try {
            bytes = restClient.get()
                    .uri(URI.create(imageUrl))
                    .retrieve()
                    .onStatus(HttpStatusCode::isError, (request, response) -> {
                        // Azure answers 403 once the SAS window closes. Say so plainly rather than
                        // surfacing a raw HTTP error the user cannot act on.
                        if (response.getStatusCode().value() == 403) {
                            throw new ExtractionFailedException(
                                    "The receipt image link expired before it could be read. Please upload the receipt again.");
                        }
                        throw new ExtractionFailedException(
                                "Could not download the receipt image (HTTP " + response.getStatusCode().value() + ").");
                    })
                    .body(byte[].class);
        } catch (ExtractionFailedException e) {
            throw e;
        } catch (Exception e) {
            throw new ExtractionFailedException("Could not download the receipt image: " + e.getMessage(), e);
        }

        if (bytes == null || bytes.length == 0) {
            throw new ExtractionFailedException("The receipt image was empty.");
        }

        if (bytes.length > MAX_IMAGE_BYTES) {
            throw new ExtractionFailedException("The receipt image is too large to process.");
        }

        return bytes;
    }
}
