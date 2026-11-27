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
        Seed seed,
        Tutor tutor
) {
    public record Jwt(String secret, long expirationMinutes) {}

    public record Cors(List<String> allowedOrigins) {}

    public record Minio(String endpoint, String accessKey, String secretKey, String bucket) {}

    public record Certificates(String verificationBaseUrl) {}

    public record Seed(boolean enabled) {}

    /**
     * AI course tutor.
     *
     * @param provider          "ollama" (local model, free, the default), "claude" (Claude API) or "none"
     * @param apiKey            Anthropic API key, for the "claude" provider only
     * @param model             model name; empty for the provider's default
     * @param baseUrl           API address; empty for the provider's default
     * @param ollamaUrl         address of the Ollama server, the default {@code baseUrl} of the "ollama" provider
     * @param maxTokens         longest answer, in tokens
     * @param messagesPerHour   questions a user may ask per hour, all courses together
     * @param maxQuestionLength longest question, in characters
     * @param historyMessages   earlier messages of the conversation sent back to the model
     * @param contextChars      course content sent to the model, in characters; 0 for the provider's default
     */
    public record Tutor(String provider, String apiKey, String model, String baseUrl, String ollamaUrl, int maxTokens,
                        int messagesPerHour, int maxQuestionLength, int historyMessages, int contextChars) {

        public Tutor {
            provider = provider == null || provider.isBlank() ? "ollama" : provider.strip().toLowerCase();
            boolean claude = provider.equals("claude");
            if (model == null || model.isBlank()) {
                model = claude ? "claude-haiku-5-5" : "qwen2.5:3b";
            }
            if (baseUrl == null || baseUrl.isBlank()) {
                baseUrl = claude ? "https://api.anthropic.com"
                        : ollamaUrl == null || ollamaUrl.isBlank() ? "http://localhost:11434" : ollamaUrl;
            }
            if (contextChars <= 0) {
                // About 30 000 tokens for Claude; a small local model only sees 8 192 tokens in all
                contextChars = claude ? 120_000 : 16_000;
            }
        }

        public boolean enabled() {
            return switch (provider) {
                case "claude" -> apiKey != null && !apiKey.isBlank();
                case "ollama" -> true;
                default -> false;
            };
        }
    }
}
