package com.example.aigateway.api;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * The subset of the OpenAI API this gateway speaks. Unknown request fields are ignored, so standard
 * OpenAI clients (including Spring AI's OpenAI starter) can call the gateway unchanged.
 */
public final class OpenAiDtos {

    private OpenAiDtos() {
    }

    // ---- Chat completions ----

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatCompletionRequest(String model, List<Message> messages, Double temperature) {
    }

    /** {@code content} is either a string or a list of parts such as {@code {"type":"text","text":"..."}}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(String role, Object content) {

        public String text() {
            if (content instanceof String s) {
                return s;
            }
            if (content instanceof List<?> parts) {
                return parts.stream()
                        .filter(p -> p instanceof Map<?, ?> m && "text".equals(m.get("type")))
                        .map(p -> String.valueOf(((Map<?, ?>) p).get("text")))
                        .collect(Collectors.joining("\n"));
            }
            return "";
        }
    }

    public record ChatCompletionResponse(String id, String object, long created, String model,
                                         List<Choice> choices, Usage usage) {
    }

    public record Choice(int index, AssistantMessage message,
                         @JsonProperty("finish_reason") String finishReason) {
    }

    public record AssistantMessage(String role, String content) {
    }

    public record Usage(@JsonProperty("prompt_tokens") int promptTokens,
                        @JsonProperty("completion_tokens") int completionTokens,
                        @JsonProperty("total_tokens") int totalTokens) {
    }

    // ---- Embeddings ----

    /** {@code input} is a string or a list of strings. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmbeddingRequest(Object input, String model,
                                   @JsonProperty("encoding_format") String encodingFormat) {

        public List<String> texts() {
            if (input instanceof String s) {
                return List.of(s);
            }
            if (input instanceof List<?> list && list.stream().allMatch(String.class::isInstance)) {
                return list.stream().map(String.class::cast).toList();
            }
            throw new IllegalArgumentException("input must be a string or a list of strings");
        }
    }

    /** {@code embedding} is a list of floats, or a base64 string when {@code encoding_format} is base64. */
    public record EmbeddingData(String object, int index, Object embedding) {
    }

    public record EmbeddingUsage(@JsonProperty("prompt_tokens") int promptTokens,
                                 @JsonProperty("total_tokens") int totalTokens) {
    }

    public record EmbeddingResponse(String object, List<EmbeddingData> data, String model, EmbeddingUsage usage) {
    }

    // ---- Errors ----

    public record ErrorResponse(Error error) {

        public static ErrorResponse of(String message, String type) {
            return new ErrorResponse(new Error(message, type));
        }
    }

    public record Error(String message, String type) {
    }
}
