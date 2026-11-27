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
import java.util.function.Consumer;

/**
 * Client for a local model served by <a href="https://ollama.com">Ollama</a> ({@code POST /api/chat}),
 * free and offline: the default for the demo. Ollama streams one JSON object per line.
 *
 * <p>Small local models have a short memory: the context window is set explicitly ({@code num_ctx}),
 * and the course content budget is smaller than with Claude (see {@link AppProperties.Tutor}).</p>
 */
public class OllamaClient implements ChatModelClient {

    private static final Logger log = LoggerFactory.getLogger(OllamaClient.class);
    /** Tokens the model can see at once: course content, conversation and answer together. */
    static final int CONTEXT_TOKENS = 8192;

    private final AppProperties.Tutor config;
    private final ObjectMapper json;
    private final HttpClient http;
    private volatile long checkedAt;
    private volatile boolean lastAvailable;

    public OllamaClient(AppProperties.Tutor config, ObjectMapper json) {
        this.config = config;
        this.json = json;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    }

    @Override
    public Usage stream(Request request, Consumer<String> onText) {
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(config.baseUrl() + "/api/chat"))
                // The first question also loads the model in memory, which can take a minute on a CPU
                .timeout(Duration.ofMinutes(5))
                .header("content-type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body(request)))
                .build();
        HttpResponse<InputStream> response;
        try {
            response = http.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
        } catch (IOException e) {
            log.warn("Ollama unreachable at {}: {}", config.baseUrl(), e.getMessage());
            throw new ChatModelException("Le tuteur IA ne répond pas : le service Ollama n'est pas démarré. "
                    + "Prévenez l'administrateur.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ChatModelException("La réponse a été interrompue.", e);
        }
        try (InputStream body = response.body()) {
            if (response.statusCode() != 200) {
                String detail = new String(body.readAllBytes(), StandardCharsets.UTF_8);
                log.warn("Ollama error {}: {}", response.statusCode(), detail);
                throw new ChatModelException(response.statusCode() == 404
                        ? "Le modèle du tuteur IA (" + config.model() + ") n'est pas encore téléchargé. Réessayez dans quelques minutes."
                        : "Le tuteur IA a rencontré une erreur. Réessayez.", null);
            }
            return readLines(body, onText);
        } catch (IOException e) {
            throw new ChatModelException("La réponse a été coupée. Réessayez.", e);
        }
    }

    /**
     * True when Ollama answers and the model is downloaded. Checked at most every 15 seconds: the
     * interface asks on every lesson page.
     */
    @Override
    public boolean available() {
        long now = System.currentTimeMillis();
        if (now - checkedAt < 15_000) {
            return lastAvailable;
        }
        boolean ok;
        try {
            HttpResponse<String> tags = http.send(HttpRequest.newBuilder(URI.create(config.baseUrl() + "/api/tags"))
                    .timeout(Duration.ofSeconds(2)).GET().build(), HttpResponse.BodyHandlers.ofString());
            ok = tags.statusCode() == 200 && hasModel(json.readTree(tags.body()), config.model());
        } catch (IOException e) {
            ok = false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            ok = false;
        }
        lastAvailable = ok;
        checkedAt = now;
        return ok;
    }

    /** "qwen2.5:3b" matches "qwen2.5:3b"; a name without tag matches its ":latest". */
    static boolean hasModel(JsonNode tags, String model) {
        String wanted = model.contains(":") ? model : model + ":latest";
        for (JsonNode m : tags.path("models")) {
            if (wanted.equals(m.path("name").asText()) || wanted.equals(m.path("model").asText())) {
                return true;
            }
        }
        return false;
    }

    String body(Request request) {
        ObjectNode root = json.createObjectNode();
        root.put("model", config.model());
        root.put("stream", true);
        root.put("keep_alive", "30m"); // keep the model loaded between questions
        ObjectNode options = root.putObject("options");
        options.put("num_ctx", CONTEXT_TOKENS);
        options.put("num_predict", request.maxTokens() != null ? request.maxTokens() : config.maxTokens());
        if (request.jsonOutput()) {
            root.put("format", "json");
        }
        options.put("temperature", 0.3); // explanations, not creative writing

        ArrayNode messages = root.putArray("messages");
        messages.addObject().put("role", "system").put("content", request.instructions() + "\n\n" + request.context());
        for (Message m : request.messages()) {
            messages.addObject().put("role", m.role()).put("content", m.text());
        }
        return root.toString();
    }

    /** One JSON object per line; the last one has {@code done: true} and the token counts. */
    Usage readLines(InputStream body, Consumer<String> onText) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8));
        String line;
        while ((line = reader.readLine()) != null) {
            if (line.isBlank()) {
                continue;
            }
            JsonNode chunk = json.readTree(line);
            if (chunk.has("error")) {
                log.warn("Ollama stream error: {}", chunk.get("error").asText());
                throw new ChatModelException("Le tuteur IA a rencontré une erreur. Réessayez.", null);
            }
            String text = chunk.path("message").path("content").asText("");
            if (!text.isEmpty()) {
                onText.accept(text);
            }
            if (chunk.path("done").asBoolean(false)) {
                String reason = chunk.path("done_reason").asText("stop");
                return new Usage(chunk.path("prompt_eval_count").asInt(), chunk.path("eval_count").asInt(), 0,
                        "length".equals(reason) ? "max_tokens" : reason);
            }
        }
        throw new ChatModelException("La réponse a été coupée. Réessayez.", null);
    }
}
