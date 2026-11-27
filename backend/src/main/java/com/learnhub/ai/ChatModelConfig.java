package com.learnhub.ai;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Picks the model behind the AI tutor from {@code app.tutor.provider}. */
@Configuration
public class ChatModelConfig {

    private static final Logger log = LoggerFactory.getLogger(ChatModelConfig.class);

    @Bean
    public ChatModelClient chatModelClient(AppProperties properties, ObjectMapper json) {
        AppProperties.Tutor tutor = properties.tutor();
        if (!tutor.enabled()) {
            log.info("AI tutor off (provider {}{})", tutor.provider(),
                    "claude".equals(tutor.provider()) ? ", no ANTHROPIC_API_KEY" : "");
        } else {
            log.info("AI tutor: {} with model {} at {}", tutor.provider(), tutor.model(), tutor.baseUrl());
        }
        return "claude".equals(tutor.provider()) ? new ClaudeClient(tutor, json) : new OllamaClient(tutor, json);
    }
}
