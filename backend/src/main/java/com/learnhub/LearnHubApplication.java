package com.learnhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the LearnHub LMS backend.
 *
 * <p>Architecture: JAX-RS resources (Jersey) under {@code /api}, Spring Data JPA on PostgreSQL,
 * MinIO for media files, STOMP over WebSocket under {@code /ws}, PDFBox for certificates.</p>
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class LearnHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(LearnHubApplication.class, args);
    }
}
