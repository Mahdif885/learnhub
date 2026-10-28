package com.learnhub.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Typed view of the {@code app.*} section of application.yml.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        Jwt jwt,
        Cors cors,
        Minio minio,
        Certificates certificates,
        Seed seed
) {
    public record Jwt(String secret, long expirationMinutes) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Minio(String endpoint, String accessKey, String secretKey, String bucket) {}

    public record Certificates(String verificationBaseUrl) {}

    public record Seed(boolean enabled) {}
}
