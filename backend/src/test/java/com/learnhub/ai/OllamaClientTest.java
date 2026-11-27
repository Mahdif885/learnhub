package com.learnhub.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.config.AppProperties;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OllamaClientTest {

    private final ObjectMapper json = new ObjectMapper();
    private final OllamaClient client = new OllamaClient(
            new AppProperties.Tutor("ollama", null, "", "", null, 600, 30, 2000, 6, 0), json);

    @Test
    void readsOneJsonObjectPerLine() throws Exception {
        String ndjson = """
                {"model":"qwen2.5:3b","message":{"role":"assistant","content":"Un état "},"done":false}

                {"model":"qwen2.5:3b","message":{"role":"assistant","content":"local."},"done":false}
                {"model":"qwen2.5:3b","message":{"role":"assistant","content":""},"done":true,"done_reason":"length","prompt_eval_count":900,"eval_count":600}
                """;
        List<String> pieces = new ArrayList<>();
        ChatModelClient.Usage usage = client.readLines(stream(ndjson), pieces::add);

        assertThat(pieces).containsExactly("Un état ", "local.");
        assertThat(usage.inputTokens()).isEqualTo(900);
        assertThat(usage.outputTokens()).isEqualTo(600);
        assertThat(usage.stopReason()).isEqualTo("max_tokens"); // "length" means the answer was cut
    }

    @Test
    void streamErrorsAndCutStreamsAreReported() {
        assertThatThrownBy(() -> client.readLines(stream("{\"error\":\"out of memory\"}\n"), s -> {}))
                .isInstanceOf(ChatModelClient.ChatModelException.class);
        assertThatThrownBy(() -> client.readLines(stream("{\"message\":{\"content\":\"Dé\"},\"done\":false}\n"), s -> {}))
                .isInstanceOf(ChatModelClient.ChatModelException.class).hasMessageContaining("coupée");
    }

    @Test
    void requestPutsInstructionsAndCourseInTheSystemMessage() throws Exception {
        JsonNode body = json.readTree(client.body(new ChatModelClient.Request("Règles", "<cours>React</cours>",
                List.of(new ChatModelClient.Message("user", "Bonjour")))));

        assertThat(body.get("model").asText()).isEqualTo("qwen2.5:3b");
        assertThat(body.get("options").get("num_ctx").asInt()).isEqualTo(OllamaClient.CONTEXT_TOKENS);
        assertThat(body.get("options").get("num_predict").asInt()).isEqualTo(600);
        assertThat(body.get("messages").get(0).get("role").asText()).isEqualTo("system");
        assertThat(body.get("messages").get(0).get("content").asText()).contains("Règles", "<cours>React</cours>");
        assertThat(body.get("messages").get(1).get("content").asText()).isEqualTo("Bonjour");
    }

    @Test
    void findsTheDownloadedModel() throws Exception {
        JsonNode tags = json.readTree("{\"models\":[{\"name\":\"qwen2.5:3b\",\"model\":\"qwen2.5:3b\"},{\"name\":\"llama3.2:latest\"}]}");
        assertThat(OllamaClient.hasModel(tags, "qwen2.5:3b")).isTrue();
        assertThat(OllamaClient.hasModel(tags, "llama3.2")).isTrue();
        assertThat(OllamaClient.hasModel(tags, "mistral")).isFalse();
    }

    private static ByteArrayInputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
