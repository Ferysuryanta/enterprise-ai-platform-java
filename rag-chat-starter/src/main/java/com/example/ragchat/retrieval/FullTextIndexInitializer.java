package com.example.ragchat.retrieval;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Membuat indeks GIN full-text di {@code vector_store.content} saat startup (idempotent).
 * Tabelnya sendiri dibuat oleh Spring AI ({@code initialize-schema: true}) sebelum runner ini jalan.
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
            log.warn("Indeks full-text tidak dibuat, pencarian keyword tetap jalan tanpa indeks: {}",
                    e.getMessage());
        }
    }
}
