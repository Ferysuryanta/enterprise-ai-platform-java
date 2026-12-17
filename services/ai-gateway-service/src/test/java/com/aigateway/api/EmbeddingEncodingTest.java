package com.aigateway.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class EmbeddingEncodingTest {

    private final float[] vector = {0.5f, -1.25f, 3.0f};

    @Test
    void floatFormatIsAList() {
        assertThat(EmbeddingEncoding.encode(vector, null)).isEqualTo(List.of(0.5f, -1.25f, 3.0f));
    }

    @Test
    void base64RoundTrips() {
        String encoded = (String) EmbeddingEncoding.encode(vector, "base64");
        assertThat(EmbeddingEncoding.decodeBase64(encoded)).containsExactly(vector);
    }
}