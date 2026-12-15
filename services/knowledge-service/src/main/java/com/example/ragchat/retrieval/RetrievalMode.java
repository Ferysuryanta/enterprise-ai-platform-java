package com.example.ragchat.retrieval;

/** How chunks are retrieved: vector only, full-text only, or both fused with RRF. */
public enum RetrievalMode {
    VECTOR, KEYWORD, HYBRID
}
