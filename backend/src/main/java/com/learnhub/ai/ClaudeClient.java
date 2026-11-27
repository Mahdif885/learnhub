package com.learnhub.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learnhub.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.function.Consumer;

/**
 * Minimal client for the Claude Messages API with streaming
 * (<a href="https://platform.claude.com/docs/en/build-with-claude/streaming">server-sent events</a>).
 *
 * <p>Plain {@link HttpClient} and Jackson, no SDK: the project only needs one call. The system prompt
 * is sent in two blocks, instructions then course content, and the second one is marked for prompt
 * caching, so follow-up questions on the same course reuse it at a fraction of the price.</p>
 */
public class ClaudeClient implements ChatModelClient {

    private static final Logger log = LoggerFactory.getLogger(ClaudeClient.class);
    private static final String API_VERSION = "2023-06-01";

    private final AppProperties.Tutor config;
    private final ObjectMapper json;
    private final HttpClient http;

    public ClaudeClient(AppProperties.Tutor config, ObjectMapper json) {
        this.config = config;
        this.json = json;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public Usage stream(Request request, Consumer<String> onText) {
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(config.baseUrl() + "/v1/messages"))
                .timeout(Duration.ofMinutes(3))
                .header("x-api-key", config.apiKey())
                .header("anthropic-version", API_VERSION)
                .header("content-type", "application/json")
                .header("accept", "text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(body(request)))
                .build();
        HttpResponse<InputStream> response;
        try {
            response = http.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
        } catch (IOException e) {
            log.warn("Claude API unreachable: {}", e.getMessage());
            throw new ChatModelException("Le tuteur IA est injoignable pour le moment. Réessayez dans un instant.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ChatModelException("La réponse a été interrompue.", e);
        }
        try (InputStream body = response.body()) {
            if (response.statusCode() != 200) {
                String detail = new String(body.readAllBytes(), StandardCharsets.UTF_8);
                log.warn("Claude API error {}: {}", response.statusCode(), detail);
                throw new ChatModelException(messageForStatus(response.statusCode()), null);
            }
            return readEvents(body, onText);
        } catch (IOException e) {
            throw new ChatModelException("La réponse a été coupée. Réessayez.", e);
        }
    }

    String body(Request request) {
        ObjectNode root = json.createObjectNode();
        root.put("model", config.model());
        root.put("max_tokens", request.maxTokens() != null ? request.maxTokens() : config.maxTokens());
        root.put("stream", true);

        ArrayNode system = root.putArray("system");
        system.addObject().put("type", "text").put("text", request.instructions());
        ObjectNode context = system.addObject().put("type", "text").put("text", request.context());
        context.putObject("cache_control").put("type", "ephemeral");

        ArrayNode messages = root.putArray("messages");
        for (Message m : request.messages()) {
            messages.addObject().put("role", m.role()).put("content", m.text());
        }
        return root.toString();
    }

    /** Reads the server-sent events: text deltas go to {@code onText}, usage is collected for the end. */
    Usage readEvents(InputStream body, Consumer<String> onText) throws IOException {
        int input = 0;
        int output = 0;
        int cacheRead = 0;
        String stopReason = null;
        BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null) {
            if (!line.startsWith("data:")) {
                continue; // "event:" lines repeat the type found in the data; blank lines separate events
            }
            JsonNode event = json.readTree(line.substring(5).trim());
            switch (event.path("type").asText()) {
                case "message_start" -> {
                    JsonNode usage = event.path("message").path("usage");
                    input = usage.path("input_tokens").asInt()
                            + usage.path("cache_creation_input_tokens").asInt();
                    cacheRead = usage.path("cache_read_input_tokens").asInt();
                }
                case "content_block_delta" -> {
                    JsonNode delta = event.path("delta");
                    // Thinking and other block types are not shown to the learner
                    if ("text_delta".equals(delta.path("type").asText())) {
                        onText.accept(delta.path("text").asText());
                    }
                }
                case "message_delta" -> {
                    output = event.path("usage").path("output_tokens").asInt(output);
                    stopReason = event.path("delta").path("stop_reason").asText(stopReason);
                }
                case "error" -> {
                    String type = event.path("error").path("type").asText();
                    log.warn("Claude API stream error: {}", event);
                    throw new ChatModelException("overloaded_error".equals(type)
                            ? "Le tuteur IA est très sollicité en ce moment. Réessayez dans une minute."
                            : "Le tuteur IA a rencontré une erreur. Réessayez.", null);
                }
                case "message_stop" -> {
                    return new Usage(input, output, cacheRead, stopReason);
                }
                default -> {
                    // ping, content_block_start/stop and future event types
                }
            }
        }
        throw new ChatModelException("La réponse a été coupée. Réessayez.", null);
    }

    static String messageForStatus(int status) {
        return switch (status) {
            case 401, 403 -> "Le tuteur IA est mal configuré (clé d'API refusée). Prévenez l'administrateur.";
            case 429 -> "Le tuteur IA a atteint sa limite d'utilisation. Réessayez dans quelques minutes.";
            case 529, 503 -> "Le tuteur IA est très sollicité en ce moment. Réessayez dans une minute.";
            default -> "Le tuteur IA a rencontré une erreur. Réessayez.";
        };
    }

}
