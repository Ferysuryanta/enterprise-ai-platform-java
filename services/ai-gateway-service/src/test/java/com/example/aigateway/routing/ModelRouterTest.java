package com.example.aigateway.routing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class ModelRouterTest {

    private final ModelRouter router = new ModelRouter("llama3.2",
            Map.of("llama3.2", List.of("llama3.2", "qwen2.5")));

    @Test
    void usesDefaultModelWhenNoneRequested() {
        assertThat(router.chatTargets(null)).containsExactly("llama3.2", "qwen2.5");
        assertThat(router.chatTargets(" ")).containsExactly("llama3.2", "qwen2.5");
    }

    @Test
    void rejectsUnknownModel() {
        assertThatThrownBy(() -> router.chatTargets("gpt-x"))
                .isInstanceOf(ModelRouter.UnknownModelException.class)
                .hasMessageContaining("gpt-x");
    }

    @Test
    void returnsPrimaryResultWithoutTryingFallback() {
        List<String> tried = new ArrayList<>();
        String result = ModelRouter.callWithFallback(List.of("a", "b"),
                model -> { tried.add(model); return "answer from " + model; },
                (model, e) -> { });
        assertThat(result).isEqualTo("answer from a");
        assertThat(tried).containsExactly("a");
    }

    @Test
    void fallsBackWhenPrimaryFails() {
        List<String> failed = new ArrayList<>();
        String result = ModelRouter.callWithFallback(List.of("a", "b"),
                model -> {
                    if (model.equals("a")) {
                        throw new IllegalStateException("timeout");
                    }
                    return "answer from " + model;
                },
                (model, e) -> failed.add(model));
        assertThat(result).isEqualTo("answer from b");
        assertThat(failed).containsExactly("a");
    }

    @Test
    void throwsWhenEveryModelFails() {
        assertThatThrownBy(() -> ModelRouter.callWithFallback(List.of("a", "b"),
                model -> { throw new IllegalStateException("down: " + model); },
                (model, e) -> { }))
                .isInstanceOf(ModelRouter.AllModelsFailedException.class)
                .hasRootCauseMessage("down: b");
    }
}
