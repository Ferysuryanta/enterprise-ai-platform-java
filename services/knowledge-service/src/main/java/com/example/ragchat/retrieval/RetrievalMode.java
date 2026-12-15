package com.example.ragchat.retrieval;

/** Cara mengambil chunk: vektor saja, full-text saja, atau gabungan keduanya (RRF). */
public enum RetrievalMode {
    VECTOR, KEYWORD, HYBRID
}
