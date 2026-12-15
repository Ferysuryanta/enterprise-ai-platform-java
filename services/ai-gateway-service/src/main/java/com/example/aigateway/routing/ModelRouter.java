package com.example.aigateway.routing;

import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;

import org.springframework.stereotype.Component;

/**
 * Decides which upstream models serve a request and tries them in order.
 *
 * <p>Kept free of Spring AI types so the routing and fallback rules can be unit-tested in isolation.
 */
@Component
public class ModelRouter {

    private final String defaultModel;
    private final Map<String, List<String>> routes;

    public ModelRouter(GatewayProperties properties) {
        this(properties.chat().defaultModel(), properties.chat().routes());
    }

    public ModelRouter(String defaultModel, Map<String, List<String>> routes) {
        this.defaultModel = defaultModel;
        this.routes = routes == null ? Map.of() : Map.copyOf(routes);
    }

    /** @return the upstream models to try for the requested model, primary first */
    public List<String> chatTargets(String requestedModel) {
        String key = requestedModel == null || requestedModel.isBlank() ? defaultModel : requestedModel;
        List<String> targets = routes.get(key);
        if (targets == null || targets.isEmpty()) {
            throw new UnknownModelException(key);
        }
        return targets;
    }

    /**
     * Calls each target in order and returns the first success.
     *
     * @param onFailure told about every target that failed, e.g. to record a fallback metric
     * @throws AllModelsFailedException when every target fails; the last error is its cause
     */
    public static <T> T callWithFallback(List<String> targets, Function<String, T> call,
                                         BiConsumer<String, RuntimeException> onFailure) {
        RuntimeException last = null;
        for (String target : targets) {
            try {
                return call.apply(target);
            } catch (RuntimeException e) {
                last = e;
                onFailure.accept(target, e);
            }
        }
        throw new AllModelsFailedException(targets, last);
    }

    public static class UnknownModelException extends RuntimeException {
        public UnknownModelException(String model) {
            super("Unknown model: " + model);
        }
    }

    public static class AllModelsFailedException extends RuntimeException {
        public AllModelsFailedException(List<String> targets, Throwable cause) {
            super("All models failed: " + targets, cause);
        }
    }
}
