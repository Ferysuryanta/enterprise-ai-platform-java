package com.example.ragchat.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.rag.warmup", havingValue = "true", matchIfMissing = true)
public class ModelWarmup implements ApplicationRunner {

    private final ChatModel chatModel;
    private final EmbeddingModel embeddingModel;

    public ModelWarmup(ChatModel chatModel, EmbeddingModel embeddingModel) {
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
    }

    @Override
    public void run(ApplicationArguments args) {
        long start = System.currentTimeMillis();
        try {
            embeddingModel.embed("warmup");
            chatModel.call("Balas satu kata: ok");
            log.info("Model siap dalam {} ms", (System.nanoTime() - start) / 1_000_000);
        } catch (RuntimeException e) {
            log.warn("Warmup gagal: {}", e.getMessage());
        }
    }


}
