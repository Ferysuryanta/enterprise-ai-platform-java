package com.example.ragchat.retrieval;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.ragchat.chat.ContextBuilder;
import com.example.ragchat.document.IngestService;

/**
 * Pencarian full-text PostgreSQL di tabel {@code vector_store} bawaan Spring AI.
 *
 * <p>Memakai konfigurasi {@code 'simple'} (tanpa stemming) karena PostgreSQL tidak punya
 * kamus bahasa Indonesia bawaan. Indeks GIN dibuat oleh {@link FullTextIndexInitializer}.
 */
@Repository
public class KeywordSearch {

    private static final String SQL = """
            SELECT id::text AS id, content,
                   metadata->>'source' AS source,
                   metadata->>'page_number' AS page
            FROM vector_store
            WHERE to_tsvector('simple', content) @@ to_tsquery('simple', ?)
            ORDER BY ts_rank_cd(to_tsvector('simple', content), to_tsquery('simple', ?)) DESC
            LIMIT ?
            """;

    private final JdbcTemplate jdbc;

    public KeywordSearch(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Document> search(String question, int limit) {
        String tsQuery = KeywordQuery.toTsQuery(question);
        if (tsQuery == null) {
            return List.of();
        }
        return jdbc.query(SQL, (rs, i) -> {
            Map<String, Object> metadata = new HashMap<>();
            if (rs.getString("source") != null) {
                metadata.put(IngestService.SOURCE_KEY, rs.getString("source"));
            }
            if (rs.getString("page") != null) {
                metadata.put(ContextBuilder.PAGE_KEY, rs.getString("page"));
            }
            return new Document(rs.getString("id"), rs.getString("content"), metadata);
        }, tsQuery, tsQuery, limit);
    }
}
