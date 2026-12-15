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
 * Retrieval gabungan: pencarian vektor (makna) + full-text PostgreSQL (kata persis, mis. kode,
 * angka, nama formulir), lalu digabung dengan Reciprocal Rank Fusion.
 *
 * <p>Pencarian vektor saja sering melewatkan istilah persis seperti "FRM-07" atau "Rp750.000";
 * full-text saja gagal saat pengguna memakai kata lain. Gabungan keduanya menutupi kelemahan
 * masing-masing.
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
        byVector.forEach(d -> byId.put(d.getId(), d)); // versi vektor membawa metadata lengkap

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
