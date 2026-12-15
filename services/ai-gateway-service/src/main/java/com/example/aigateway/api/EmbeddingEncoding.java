package com.example.aigateway.api;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/** Encodes an embedding the way the OpenAI API does for {@code float} and {@code base64} formats. */
public final class EmbeddingEncoding {

    private EmbeddingEncoding() {
    }

    public static Object encode(float[] vector, String encodingFormat) {
        if ("base64".equalsIgnoreCase(encodingFormat)) {
            ByteBuffer buffer = ByteBuffer.allocate(vector.length * Float.BYTES).order(ByteOrder.LITTLE_ENDIAN);
            for (float v : vector) {
                buffer.putFloat(v);
            }
            return Base64.getEncoder().encodeToString(buffer.array());
        }
        List<Float> values = new ArrayList<>(vector.length);
        for (float v : vector) {
            values.add(v);
        }
        return values;
    }

    /** Inverse of the base64 encoding; used in tests and handy when debugging clients. */
    public static float[] decodeBase64(String encoded) {
        ByteBuffer buffer = ByteBuffer.wrap(Base64.getDecoder().decode(encoded)).order(ByteOrder.LITTLE_ENDIAN);
        float[] vector = new float[buffer.remaining() / Float.BYTES];
        for (int i = 0; i < vector.length; i++) {
            vector[i] = buffer.getFloat();
        }
        return vector;
    }
}
