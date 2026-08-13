package com.snow.weir.provider;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class LlmProviderFactory {

    private static final String DEFAULT_PROVIDER = "ollama";

    private final Map<String, LlmProvider> providersByName;

    public LlmProviderFactory(List<LlmProvider> providers) {
        this.providersByName = providers.stream()
                .collect(Collectors.toMap(LlmProvider::name, p -> p));
    }

    /**
     * Model strings are "{provider}/{model}" (e.g. "ollama/phi3", "openai/gpt-4o-mini").
     * No prefix falls back to the local Ollama provider.
     */
    public ResolvedProvider resolve(String modelField) {
        int slash = modelField.indexOf('/');
        String providerName = slash == -1 ? DEFAULT_PROVIDER : modelField.substring(0, slash);
        String bareModel = slash == -1 ? modelField : modelField.substring(slash + 1);

        LlmProvider provider = providersByName.get(providerName);
        if (provider == null) {
            throw new IllegalArgumentException("Unknown provider: " + providerName);
        }
        return new ResolvedProvider(provider, bareModel);
    }

    public record ResolvedProvider(LlmProvider provider, String bareModel) {}
}
