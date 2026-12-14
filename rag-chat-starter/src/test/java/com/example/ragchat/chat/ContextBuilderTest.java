package com.example.ragchat.chat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;

class ContextBuilderTest {

    private final List<Document> docs = List.of(
            new Document("Cuti tahunan 12 hari.", Map.of("source", "sop-hr.pdf", "page_number", 3)),
            new Document("Cuti bisa diambil setelah 1 tahun.", Map.of("source", "sop-hr.pdf", "page_number", 3)),
            new Document("Lembur dibayar 1,5x.", Map.of("source", "kebijakan-gaji.pdf", "page_number", 7)));

    @Test
    void buildMenyertakanSumberDanIsi() {
        String context = ContextBuilder.build(docs);

        assertThat(context)
                .contains("[Sumber: sop-hr.pdf, halaman 3]")
                .contains("Cuti tahunan 12 hari.")
                .contains("[Sumber: kebijakan-gaji.pdf, halaman 7]");
    }

    @Test
    void sourcesTidakDuplikat() {
        List<ContextBuilder.Source> sources = ContextBuilder.sources(docs);

        assertThat(sources).containsExactly(
                new ContextBuilder.Source("sop-hr.pdf", "3"),
                new ContextBuilder.Source("kebijakan-gaji.pdf", "7"));
    }
}
