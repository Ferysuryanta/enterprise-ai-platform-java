package com.example.ragchat.document;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Query langsung ke tabel vector_store bawaan Spring AI untuk mengelola dokumen.
 */
@Repository
public class DocumentRepository {

    private final JdbcTemplate jdbc;

    public DocumentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<DocumentSummary> findAll() {
        return jdbc.query("""
                SELECT metadata->>'source' AS source, COUNT(*) AS chunks
                FROM vector_store
                GROUP BY metadata->>'source'
                ORDER BY source
                """,
                (rs, i) -> new DocumentSummary(rs.getString("source"), rs.getInt("chunks")));
    }

    public int deleteBySource(String source) {
        return jdbc.update("DELETE FROM vector_store WHERE metadata->>'source' = ?", source);
    }

    public record DocumentSummary(String fileName, int chunks) {
    }
}
