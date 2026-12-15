package com.example.aigateway.routing;

import java.util.List;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Gateway settings from the {@code gateway.*} properties.
 *
 * @param apiKey    shared key clients must send as a bearer token; empty disables the check
 * @param chat      chat routing: the default model and, per requested model, the upstream models to try
 * @param embedding the single embedding model this gateway serves
 */
@ConfigurationProperties("gateway")
public record GatewayProperties(String apiKey, Chat chat, Embedding embedding) {

    public record Chat(String defaultModel, Map<String, List<String>> routes) {
    }

    public record Embedding(String model) {
    }
}
