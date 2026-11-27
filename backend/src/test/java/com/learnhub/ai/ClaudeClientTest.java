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

class ClaudeClientTest {

    private final ObjectMapper json = new ObjectMapper();
    private final ClaudeClient client = new ClaudeClient(
            new AppProperties.Tutor("claude", "key", "", "", null, 800, 30, 2000, 10, 0), json);

    @Test
    void readsTextDeltasAndUsageAndSkipsOtherBlocks() throws Exception {
        String sse = """
                event: message_start
                data: {"type":"message_start","message":{"usage":{"input_tokens":120,"cache_read_input_tokens":3000,"output_tokens":1}}}

                event: ping
                data: {"type":"ping"}

                event: content_block_delta
                data: {"type":"content_block_delta","index":0,"delta":{"type":"thinking_delta","thinking":"hmm"}}

                event: content_block_delta
                data: {"type":"content_block_delta","index":1,"delta":{"type":"text_delta","text":"Un composant "}}

                event: content_block_delta
                data: {"type":"content_block_delta","index":1,"delta":{"type":"text_delta","text":"React."}}

                event: message_delta
                data: {"type":"message_delta","delta":{"stop_reason":"end_turn"},"usage":{"output_tokens":42}}

                event: message_stop
                data: {"type":"message_stop"}
                """;
        List<String> pieces = new ArrayList<>();
        ChatModelClient.Usage usage = client.readEvents(stream(sse), pieces::add);

        assertThat(pieces).containsExactly("Un composant ", "React.");
        assertThat(usage.inputTokens()).isEqualTo(120);
        assertThat(usage.cacheReadTokens()).isEqualTo(3000);
        assertThat(usage.outputTokens()).isEqualTo(42);
        assertThat(usage.stopReason()).isEqualTo("end_turn");
    }

    @Test
    void errorEventAndCutStreamBecomeReadableErrors() {
        String overloaded = """
                data: {"type":"message_start","message":{"usage":{"input_tokens":1}}}
                data: {"type":"error","error":{"type":"overloaded_error","message":"Overloaded"}}
                """;
        assertThatThrownBy(() -> client.readEvents(stream(overloaded), s -> {}))
                .isInstanceOf(ChatModelClient.ChatModelException.class).hasMessageContaining("sollicité");

        String cut = """
                data: {"type":"content_block_delta","delta":{"type":"text_delta","text":"Début"}}
                """;
        assertThatThrownBy(() -> client.readEvents(stream(cut), s -> {}))
                .isInstanceOf(ChatModelClient.ChatModelException.class).hasMessageContaining("coupée");
    }

    @Test
    void requestCachesTheCourseContextAndStreams() throws Exception {
        JsonNode body = json.readTree(client.body(new ChatModelClient.Request("Règles", "<cours>…</cours>",
                List.of(new ChatModelClient.Message("user", "Bonjour")))));

        assertThat(body.get("model").asText()).isEqualTo("claude-haiku-5-5");
        assertThat(body.get("max_tokens").asInt()).isEqualTo(800);
        assertThat(body.get("stream").asBoolean()).isTrue();
        assertThat(body.get("system")).hasSize(2);
        assertThat(body.get("system").get(0).has("cache_control")).isFalse();
        assertThat(body.get("system").get(1).get("cache_control").get("type").asText()).isEqualTo("ephemeral");
        assertThat(body.get("messages").get(0).get("content").asText()).isEqualTo("Bonjour");
    }

    @Test
    void providerDefaults() {
        AppProperties.Tutor claude = new AppProperties.Tutor("claude", "", null, null, null, 800, 30, 2000, 10, 0);
        assertThat(claude.enabled()).isFalse(); // no key
        assertThat(claude.model()).isEqualTo("claude-haiku-5-5");
        assertThat(claude.baseUrl()).isEqualTo("https://api.anthropic.com");
        assertThat(claude.contextChars()).isEqualTo(120_000);

        AppProperties.Tutor local = new AppProperties.Tutor(null, null, "", "", null, 800, 30, 2000, 10, 0);
        assertThat(local.provider()).isEqualTo("ollama");
        assertThat(local.enabled()).isTrue();
        assertThat(local.model()).isEqualTo("qwen2.5:3b");
        assertThat(local.contextChars()).isEqualTo(16_000);

        assertThat(new AppProperties.Tutor("none", null, "", "", null, 800, 30, 2000, 10, 0).enabled()).isFalse();
    }

    @Test
    void httpErrorsGetAMessageForTheLearner() {
        assertThat(ClaudeClient.messageForStatus(401)).contains("clé d'API");
        assertThat(ClaudeClient.messageForStatus(529)).contains("sollicité");
        assertThat(ClaudeClient.messageForStatus(500)).contains("erreur");
    }

    private static ByteArrayInputStream stream(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }
}
