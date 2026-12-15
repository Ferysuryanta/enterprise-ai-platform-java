package com.example.aigateway.api;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.example.aigateway.model.ModelGateway;
import com.example.aigateway.routing.GatewayProperties;
import com.example.aigateway.routing.ModelRouter;

/**
 * OpenAI-compatible endpoints. Both {@code /v1/...} and bare paths are served, so clients work
 * whether or not their base URL already ends in {@code /v1}.
 */
@RestController
public class OpenAiController {

    private final ModelGateway gateway;
    private final String apiKey;

    public OpenAiController(ModelGateway gateway, GatewayProperties properties) {
        this.gateway = gateway;
        this.apiKey = properties.apiKey();
    }

    @PostMapping({"/v1/chat/completions", "/chat/completions"})
    public OpenAiDtos.ChatCompletionResponse chat(
            @RequestHeader(name = "Authorization", required = false) String authorization,
            @RequestBody OpenAiDtos.ChatCompletionRequest request) {
        checkKey(authorization);
        if (request.messages() == null || request.messages().isEmpty()) {
            throw new IllegalArgumentException("messages must not be empty");
        }
        ModelGateway.ChatResult result = gateway.chat(request.model(), request.messages(), request.temperature());
        return new OpenAiDtos.ChatCompletionResponse(
                "chatcmpl-" + UUID.randomUUID(),
                "chat.completion",
                Instant.now().getEpochSecond(),
                result.model(),
                List.of(new OpenAiDtos.Choice(0, new OpenAiDtos.AssistantMessage("assistant", result.text()), "stop")),
                new OpenAiDtos.Usage(result.promptTokens(), result.completionTokens(),
                        result.promptTokens() + result.completionTokens()));
    }

    @PostMapping({"/v1/embeddings", "/embeddings"})
    public OpenAiDtos.EmbeddingResponse embeddings(
            @RequestHeader(name = "Authorization", required = false) String authorization,
            @RequestBody OpenAiDtos.EmbeddingRequest request) {
        checkKey(authorization);
        ModelGateway.EmbeddingResult result = gateway.embed(request.model(), request.texts());
        List<OpenAiDtos.EmbeddingData> data = new ArrayList<>();
        for (int i = 0; i < result.vectors().size(); i++) {
            data.add(new OpenAiDtos.EmbeddingData("embedding", i,
                    EmbeddingEncoding.encode(result.vectors().get(i), request.encodingFormat())));
        }
        return new OpenAiDtos.EmbeddingResponse("list", data, result.model(), new OpenAiDtos.EmbeddingUsage(0, 0));
    }

    private void checkKey(String authorization) {
        if (apiKey != null && !apiKey.isBlank() && !("Bearer " + apiKey).equals(authorization)) {
            throw new UnauthorizedException();
        }
    }

    // ---- Errors in the OpenAI error format ----

    static class UnauthorizedException extends RuntimeException {
    }

    @ExceptionHandler(UnauthorizedException.class)
    ResponseEntity<OpenAiDtos.ErrorResponse> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(OpenAiDtos.ErrorResponse.of("Invalid or missing API key", "authentication_error"));
    }

    @ExceptionHandler(ModelRouter.UnknownModelException.class)
    ResponseEntity<OpenAiDtos.ErrorResponse> unknownModel(ModelRouter.UnknownModelException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(OpenAiDtos.ErrorResponse.of(e.getMessage(), "invalid_request_error"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<OpenAiDtos.ErrorResponse> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest()
                .body(OpenAiDtos.ErrorResponse.of(e.getMessage(), "invalid_request_error"));
    }

    @ExceptionHandler(ModelRouter.AllModelsFailedException.class)
    ResponseEntity<OpenAiDtos.ErrorResponse> upstreamFailed(ModelRouter.AllModelsFailedException e) {
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(OpenAiDtos.ErrorResponse.of(e.getMessage(), "upstream_error"));
    }
}
