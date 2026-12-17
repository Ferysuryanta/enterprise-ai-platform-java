package com.aigateway.routing;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Map;

@ConfigurationProperties("gateway")
public record GatewayProperties(
        String apiKey,
        Chat chat,
        Embedding embedding
) {

    public record Chat(String defaultModel, Map<String, List<String>> routes) {}

    public record Embedding(String model) {}
}
