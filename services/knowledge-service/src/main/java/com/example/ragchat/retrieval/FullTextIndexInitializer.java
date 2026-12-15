package com.example.ragchat.retrieval;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Creates a full-text GIN index on {@code vector_store.content} at startup (idempotent).
 * The table itself is created by Spring AI ({@code initialize-schema: true}) before this runner runs.
 */
@Slf4j
@Component
@Order(0)
public class FullTextIndexInitializer implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public FullTextIndexInitializer(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            jdbc.execute("""
                    CREATE INDEX IF NOT EXISTS vector_store_content_fts
                    ON vector_store USING GIN (to_tsvector('simple', content))
                    """);
        } catch (RuntimeException e) {
            log.warn("Full-text index not created; keyword search still works without it: {}",
                    e.getMessage());
        }
    }
}
