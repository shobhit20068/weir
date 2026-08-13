package com.snow.weir.provider;

import com.snow.weir.chat.ChatCompletionRequest;
import com.snow.weir.chat.ChatCompletionResponse;
import com.snow.weir.chat.ChatMessage;
import com.snow.weir.chat.Usage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class OpenAiProvider implements LlmProvider {

    private final WebClient webClient;
    private final String apiKey;

    public OpenAiProvider(WebClient.Builder webClientBuilder,
                           @Value("${weir.providers.openai.base-url}") String baseUrl,
                           @Value("${weir.providers.openai.api-key}") String apiKey) {
        this.webClient = webClientBuilder.baseUrl(baseUrl).build();
        this.apiKey = apiKey;
    }

    @Override
    public String name() {
        return "openai";
    }

    @Override
    public Mono<ProviderResult> chat(String model, List<ChatMessage> messages, Double temperature) {
        if (apiKey == null || apiKey.isBlank()) {
            return Mono.error(new IllegalStateException(
                    "OPENAI_API_KEY is not configured — set it before routing traffic to openai/*"));
        }

        ChatCompletionRequest requestBody = new ChatCompletionRequest();
        requestBody.setModel(model);
        requestBody.setMessages(messages);
        requestBody.setTemperature(temperature);

        return webClient.post()
                .uri("/v1/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(ChatCompletionResponse.class)
                .map(response -> {
                    String content = response.getChoices() == null || response.getChoices().isEmpty()
                            ? ""
                            : response.getChoices().get(0).getMessage().getContent();
                    Usage usage = response.getUsage();
                    return new ProviderResult(content, usage.getPromptTokens(), usage.getCompletionTokens());
                });
    }
}
