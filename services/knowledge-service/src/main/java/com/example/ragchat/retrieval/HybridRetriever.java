package com.example.ragchat.retrieval;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Hybrid retrieval: vector search (meaning) + PostgreSQL full-text search (exact terms such as
 * codes, numbers and form names), fused with Reciprocal Rank Fusion.
 *
 * <p>Vector search alone often misses exact terms such as "FRM-07" or "Rp750.000";
 * full-text alone fails when users phrase things differently. Combining both covers
 * each one's weakness.
 */
@Slf4j
@Service
public class HybridRetriever {

    private final VectorStore vectorStore;
    private final KeywordSearch keywordSearch;
    private final RetrievalMode defaultMode;
    private final int topK;
    private final int candidates;
    private final double similarityThreshold;

    public HybridRetriever(VectorStore vectorStore,
                           KeywordSearch keywordSearch,
                           @Value("${app.rag.retrieval-mode:HYBRID}") RetrievalMode defaultMode,
                           @Value("${app.rag.top-k:5}") int topK,
                           @Value("${app.rag.candidates:20}") int candidates,
                           @Value("${app.rag.similarity-threshold:0.5}") double similarityThreshold) {
        this.vectorStore = vectorStore;
        this.keywordSearch = keywordSearch;
        this.defaultMode = defaultMode;
        this.topK = topK;
        this.candidates = Math.max(candidates, topK);
        this.similarityThreshold = similarityThreshold;
    }

    public List<Document> retrieve(String question) {
        return retrieve(question, defaultMode, topK);
    }

    public List<Document> retrieve(String question, RetrievalMode mode, int k) {
        return switch (mode) {
            case VECTOR -> vector(question, k);
            case KEYWORD -> keywordSearch.search(question, k);
            case HYBRID -> hybrid(question, k);
        };
    }

    private List<Document> vector(String question, int k) {
        return vectorStore.similaritySearch(SearchRequest.builder()
                .query(question)
                .topK(k)
                .similarityThreshold(similarityThreshold)
                .build());
    }

    private List<Document> hybrid(String question, int k) {
        List<Document> byVector = vector(question, candidates);
        List<Document> byKeyword = keywordSearch.search(question, candidates);

        Map<String, Document> byId = new HashMap<>();
        byKeyword.forEach(d -> byId.put(d.getId(), d));
        byVector.forEach(d -> byId.put(d.getId(), d)); // the vector result carries the full metadata

        List<Document> fused = RankFusion.fuse(RankFusion.DEFAULT_K,
                        byVector.stream().map(Document::getId).toList(),
                        byKeyword.stream().map(Document::getId).toList())
                .stream()
                .limit(k)
                .map(s -> byId.get(s.id()))
                .toList();

        log.debug("hybrid: vector={} keyword={} fused={}", byVector.size(), byKeyword.size(), fused.size());
        return fused;
    }
}
