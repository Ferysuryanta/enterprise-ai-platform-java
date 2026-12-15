package com.example.ragchat.chat;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.document.Document;

import com.example.ragchat.document.IngestService;

/**
 * Menyusun potongan dokumen hasil retrieval menjadi teks konteks untuk LLM,
 * dan daftar sumber untuk ditampilkan ke pengguna.
 */
public final class ContextBuilder {

    public static final String PAGE_KEY = "page_number";

    private ContextBuilder() {
    }

    public static String build(List<Document> docs) {
        return docs.stream()
                .map(d -> "[Sumber: %s, halaman %s]%n%s".formatted(
                        d.getMetadata().getOrDefault(IngestService.SOURCE_KEY, "tidak diketahui"),
                        d.getMetadata().getOrDefault(PAGE_KEY, "-"),
                        d.getText()))
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    public static List<Source> sources(List<Document> docs) {
        return docs.stream()
                .map(d -> new Source(
                        String.valueOf(d.getMetadata().getOrDefault(IngestService.SOURCE_KEY, "tidak diketahui")),
                        String.valueOf(d.getMetadata().getOrDefault(PAGE_KEY, "-"))))
                .distinct()
                .toList();
    }

    public record Source(String fileName, String page) {
    }
}
