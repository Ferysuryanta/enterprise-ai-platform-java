package com.example.aigateway.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class OpenAiDtosTest {

    @Test
    void messageTextFromPlainString() {
        assertThat(new OpenAiDtos.Message("user", "hello").text()).isEqualTo("hello");
    }

    @Test
    void messageTextFromContentParts() {
        OpenAiDtos.Message message = new OpenAiDtos.Message("user", List.of(
                Map.of("type", "text", "text", "first"),
                Map.of("type", "image_url", "image_url", Map.of("url", "x")),
                Map.of("type", "text", "text", "second")));
        assertThat(message.text()).isEqualTo("first\nsecond");
    }

    @Test
    void embeddingInputAsStringOrList() {
        assertThat(new OpenAiDtos.EmbeddingRequest("one", null, null).texts()).containsExactly("one");
        assertThat(new OpenAiDtos.EmbeddingRequest(List.of("a", "b"), null, null).texts()).containsExactly("a", "b");
    }

    @Test
    void embeddingInputRejectsTokenArrays() {
        assertThatThrownBy(() -> new OpenAiDtos.EmbeddingRequest(List.of(1, 2, 3), null, null).texts())
                .isInstanceOf(IllegalArgumentException.class);
    }
}
