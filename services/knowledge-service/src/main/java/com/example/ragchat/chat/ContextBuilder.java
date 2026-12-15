package com.example.ragchat.chat;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.ai.document.Document;

import com.example.ragchat.document.IngestService;

/**
 * Turns retrieved document chunks into context text for the LLM,
 * and into a list of sources to show to the user.
 */
public final class ContextBuilder {

    public static final String PAGE_KEY = "page_number";

    private ContextBuilder() {
    }

    public static String build(List<Document> docs) {
        return docs.stream()
                .map(d -> "[Source: %s, page %s]%n%s".formatted(
                        d.getMetadata().getOrDefault(IngestService.SOURCE_KEY, "unknown"),
                        d.getMetadata().getOrDefault(PAGE_KEY, "-"),
                        d.getText()))
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    public static List<Source> sources(List<Document> docs) {
        return docs.stream()
                .map(d -> new Source(
                        String.valueOf(d.getMetadata().getOrDefault(IngestService.SOURCE_KEY, "unknown")),
                        String.valueOf(d.getMetadata().getOrDefault(PAGE_KEY, "-"))))
                .distinct()
                .toList();
    }

    public record Source(String fileName, String page) {
    }
}
