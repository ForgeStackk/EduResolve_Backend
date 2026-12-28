package com.forgeStackk.EduResolve.ai.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class OpenAiChatServiceTest {

    private static final String FALLBACK =
            "AI is currently unavailable. Please consult your textbook or teacher.";

    private OpenAiChatService service;

    @BeforeEach
    void setUp() {
        service = new OpenAiChatService(WebClient.builder());
        ReflectionTestUtils.setField(service, "apiKey", " ");
    }

    @Test
    void reportsDisabledWhenApiKeyIsBlank() {
        assertThat(service.isEnabled()).isFalse();
    }

    @Test
    void blockingChatReturnsFallbackWithoutCallingExternalServiceWhenDisabled() {
        assertThat(service.chat(List.of(Map.of("role", "user", "content", "Question"))))
                .isEqualTo(FALLBACK);
    }

    @Test
    void streamingChatEmitsFallbackWithoutCallingExternalServiceWhenDisabled() {
        assertThat(service.chatStream(List.of(Map.of("role", "user", "content", "Question"))).collectList().block())
                .containsExactly(FALLBACK);
    }

    @Test
    void reportsEnabledWhenApiKeyIsPresent() {
        ReflectionTestUtils.setField(service, "apiKey", "configured-test-key");

        assertThat(service.isEnabled()).isTrue();
    }
}
