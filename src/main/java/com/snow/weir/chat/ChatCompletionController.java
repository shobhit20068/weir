package com.snow.weir.chat;

import com.snow.weir.provider.LlmProvider;
import com.snow.weir.provider.LlmProviderFactory;
import com.snow.weir.provider.LlmProviderFactory.ResolvedProvider;
import com.snow.weir.provider.ProviderResult;
import com.snow.weir.usage.UsageLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/v1")
public class ChatCompletionController {

    private final LlmProviderFactory providerFactory;
    private final UsageLogService usageLogService;

    public ChatCompletionController(LlmProviderFactory providerFactory, UsageLogService usageLogService) {
        this.providerFactory = providerFactory;
        this.usageLogService = usageLogService;
    }

    @PostMapping("/chat/completions")
    public Mono<ResponseEntity<ChatCompletionResponse>> chatCompletions(@RequestBody ChatCompletionRequest request) {
        ResolvedProvider resolved;
        try {
            resolved = providerFactory.resolve(request.getModel());
        } catch (IllegalArgumentException ex) {
            return Mono.just(ResponseEntity.badRequest().build());
        }

        LlmProvider provider = resolved.provider();
        String bareModel = resolved.bareModel();
        long start = System.currentTimeMillis();

        return provider.chat(bareModel, request.getMessages(), request.getTemperature())
                .flatMap(result -> {
                    long latencyMs = System.currentTimeMillis() - start;
                    ChatCompletionResponse response = toResponse(request.getModel(), result);

                    return usageLogService.record(provider.name(), bareModel,
                                    result.getPromptTokens(), result.getCompletionTokens(), latencyMs, "success")
                            .thenReturn(ResponseEntity.ok(response));
                })
                .onErrorResume(error -> {
                    long latencyMs = System.currentTimeMillis() - start;
                    log.warn("Chat completion failed for model {}: {}", request.getModel(), error.getMessage());

                    return usageLogService.record(provider.name(), bareModel, 0, 0, latencyMs, "error")
                            .then(Mono.just(ResponseEntity.status(HttpStatus.BAD_GATEWAY).<ChatCompletionResponse>build()));
                });
    }

    private ChatCompletionResponse toResponse(String requestedModel, ProviderResult result) {
        ChatMessage message = new ChatMessage("assistant", result.getContent());
        Choice choice = new Choice(0, message, "stop");
        Usage usage = new Usage(result.getPromptTokens(), result.getCompletionTokens());

        return new ChatCompletionResponse(
                "chatcmpl-" + UUID.randomUUID(),
                System.currentTimeMillis() / 1000,
                requestedModel,
                List.of(choice),
                usage
        );
    }
}
