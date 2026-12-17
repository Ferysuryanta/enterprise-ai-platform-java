package com.aigateway.model;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.aigateway.api.OpenAiDtos;
import com.aigateway.routing.GatewayProperties;
import com.aigateway.routing.ModelRouter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.stereotype.Service;


import io.micrometer.core.instrument.MeterRegistry;

@Service
public class ModelGateway {

    private static final Logger log = LoggerFactory.getLogger(ModelGateway.class);

    private final ChatModel chatModel;
    private final EmbeddingModel embeddingModel;
    private final ModelRouter router;
    private final String embeddingModelName;
    private final MeterRegistry meters;

    public ModelGateway(ChatModel chatModel, EmbeddingModel embeddingModel, ModelRouter router,
                        GatewayProperties properties, MeterRegistry meters) {
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
        this.router = router;
        this.embeddingModelName = properties.embedding().model();
        this.meters = meters;
    }

    public ChatResult chat(String requestedModel, List<OpenAiDtos.Message> messages, Double temperature) {
        List<String> targets = router.chatTargets(requestedModel);
        return ModelRouter.callWithFallback(targets,
                model -> chatOnce(model, messages, temperature),
                (model, error) -> {
                    log.warn("chat model {} failed, trying next: {}", model, error.getMessage());
                    meters.counter("gateway.fallbacks", "model", model).increment();
                });
    }

    private ChatResult chatOnce(String model, List<OpenAiDtos.Message> messages, Double temperature) {
        long start = System.nanoTime();
        String outcome = "error";
        try {
            OllamaChatOptions.Builder builder = OllamaChatOptions.builder().model(model);
            if(temperature != null) {
                builder.temperature(temperature);
            }

            OllamaChatOptions options = builder.build();
            ChatResponse response = chatModel.call(new Prompt(toSpringMessages(messages), options));
            Generation result = response.getResult();
            assert result != null;
            String text = result.getOutput().getText();
            Usage usage = response.getMetadata().getUsage();
            usage.getPromptTokens();
            int promptTokens = usage.getPromptTokens();
            usage.getCompletionTokens();
            int completionTokens = usage.getCompletionTokens();
            meters.counter("gateway.tokens", "model", model, "type", "prompt").increment(promptTokens);
            meters.counter("gateway.tokens", "model", model, "type", "completion").increment(completionTokens);
            outcome = "success";
            return new ChatResult(model, text == null ? "" : text, promptTokens, completionTokens);
        } finally {
            meters.timer("gateway.requests", "operation", "chat", "model", model, "outcome", outcome)
                    .record(System.nanoTime() - start, TimeUnit.NANOSECONDS);
        }
    }

    public EmbeddingResult embed(String requestedModel, List<String> texts) {
        if (requestedModel != null && !requestedModel.isBlank() && !requestedModel.equals(embeddingModelName)) {
            throw new ModelRouter.UnknownModelException(requestedModel);
        }
        long start = System.nanoTime();
        String outcome = "error";
        try {
            List<float[]> vectors = embeddingModel.embed(texts);
            outcome = "success";
            return new EmbeddingResult(embeddingModelName, vectors);
        } finally {
            meters.timer("gateway.requests", "operation", "embedding", "model", embeddingModelName, "outcome", outcome)
                    .record(System.nanoTime() - start, TimeUnit.NANOSECONDS);
        }
    }

    private static List<Message> toSpringMessages(List<OpenAiDtos.Message> messages) {
        List<Message> result = new ArrayList<>();
        for (OpenAiDtos.Message m : messages) {
            String text = m.text();
            switch (m.role() == null ? "user" : m.role()) {
                case "system", "developer" -> result.add(new SystemMessage(text));
                case "assistant" -> result.add(new AssistantMessage(text));
                default -> result.add(new UserMessage(text));
            }
        }
        return result;
    }

    public record ChatResult(String model, String text, int promptTokens, int completionTokens) {
    }

    public record EmbeddingResult(String model, List<float[]> vectors) {
    }
}