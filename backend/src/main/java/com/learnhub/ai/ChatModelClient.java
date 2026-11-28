package com.learnhub.ai;

import java.util.List;
import java.util.function.Consumer;

/**
 * A language model that answers the AI tutor, with the answer streamed piece by piece. Also used to draft quiz
 * questions for trainers ({@code maxTokens} and {@code jsonOutput} in the request).
 * Implementations: {@link OllamaClient} (local, free, the default) and {@link ClaudeClient} (Claude API).
 * The one used is chosen with {@code app.tutor.provider}, see {@link ChatModelConfig}.
 */
public interface ChatModelClient {

    /** A message of the conversation sent to the model: {@code role} is "user" or "assistant". */
    record Message(String role, String text) {}

    /**
     * @param instructions stable instructions (role, rules)
     * @param context      course content
     * @param messages     the conversation, starting with and ending with a user message
     * @param maxTokens    answer length limit; null for the configured one
     * @param jsonOutput   ask for a JSON object only (Ollama's JSON mode)
     */
    record Request(String instructions, String context, List<Message> messages, Integer maxTokens, boolean jsonOutput) {

        /** A tutor answer: the configured length, free text. */
        public Request(String instructions, String context, List<Message> messages) {
            this(instructions, context, messages, null, false);
        }
    }

    /** Token usage reported once the answer is complete ({@code stopReason} "max_tokens" when cut). */
    record Usage(int inputTokens, int outputTokens, int cacheReadTokens, String stopReason) {}

    /**
     * Sends the request and calls {@code onText} with each piece of text as it arrives.
     *
     * @throws ChatModelException with a message that can be shown to the learner
     */
    Usage stream(Request request, Consumer<String> onText);

    /** Whether the model can answer now (a local server may be stopped). Must return quickly. */
    default boolean available() {
        return true;
    }

    /** An error whose message is meant for the learner. */
    class ChatModelException extends RuntimeException {
        public ChatModelException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
