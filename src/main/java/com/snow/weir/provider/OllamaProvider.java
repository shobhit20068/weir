package com.snow.weir.provider;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.snow.weir.chat.ChatMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
public class OllamaProvider implements LlmProvider {

    private final WebClient webClient;

    public OllamaProvider(WebClient.Builder webClientBuilder,
                           @Value("${weir.providers.ollama.base-url}") String baseUrl) {
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
    }

    @Override
    public String name() {
        return "ollama";
    }

    @Override
    public Mono<ProviderResult> chat(String model, List<ChatMessage> messages, Double temperature) {
        Map<String, Object> requestBody = Map.of(
                "model", model,
                "messages", messages,
                "stream", false
        );

        return webClient.post()
                .uri("/api/chat")
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(OllamaChatResponse.class)
                .map(response -> new ProviderResult(
                        response.message == null ? "" : response.message.content,
                        response.promptEvalCount,
                        response.evalCount
                ));
    }

    private static class OllamaChatResponse {
        public OllamaMessage message;

        @JsonProperty("prompt_eval_count")
        public int promptEvalCount;

        @JsonProperty("eval_count")
        public int evalCount;
    }

    private static class OllamaMessage {
        public String role;
        public String content;
    }
}
