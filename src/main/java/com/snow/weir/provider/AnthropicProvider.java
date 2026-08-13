package com.snow.weir.provider;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.snow.weir.chat.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class AnthropicProvider implements LlmProvider {

    private static final String ANTHROPIC_VERSION = "2023-06-01";
    private static final int DEFAULT_MAX_TOKENS = 1024;

    private final WebClient webClient;
    private final String apiKey;

    public AnthropicProvider(WebClient.Builder webClientBuilder,
                              @Value("${weir.providers.anthropic.base-url}") String baseUrl,
                              @Value("${weir.providers.anthropic.api-key}") String apiKey) {
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    @Override
    public String name() {
        return "anthropic";
    }

    @Override
    public Mono<ProviderResult> chat(String model, List<ChatMessage> messages, Double temperature) {
        if (apiKey == null || apiKey.isBlank()) {
            return Mono.error(new IllegalStateException(
                    "ANTHROPIC_API_KEY is not configured — set it before routing traffic to anthropic/*"));
        }

        // Anthropic takes the system prompt as a top-level field, not a message with role=system.
        String systemPrompt = messages.stream()
                .filter(m -> "system".equals(m.getRole()))
                .map(ChatMessage::getContent)
                .collect(Collectors.joining("\n"));

        List<ChatMessage> conversation = messages.stream()
                .filter(m -> !"system".equals(m.getRole()))
                .toList();

        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("model", model);
        requestBody.put("max_tokens", DEFAULT_MAX_TOKENS);
        requestBody.put("messages", conversation);
        if (!systemPrompt.isBlank()) {
            requestBody.put("system", systemPrompt);
        }
        if (temperature != null) {
            requestBody.put("temperature", temperature);
        }

        return webClient.post()
                .uri("/v1/messages")
                .header("x-api-key", apiKey)
                .header("anthropic-version", ANTHROPIC_VERSION)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(AnthropicMessageResponse.class)
                .map(response -> new ProviderResult(
                        response.content == null || response.content.isEmpty() ? "" : response.content.get(0).text,
                        response.usage.inputTokens,
                        response.usage.outputTokens
                ));
    }

    private static class AnthropicMessageResponse {
        public List<AnthropicContentBlock> content;
        public AnthropicUsage usage;
    }

    private static class AnthropicContentBlock {
        public String type;
        public String text;
    }

    private static class AnthropicUsage {
        @JsonProperty("input_tokens")
        public int inputTokens;

        @JsonProperty("output_tokens")
        public int outputTokens;
    }
}
