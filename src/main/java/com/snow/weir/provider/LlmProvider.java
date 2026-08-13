package com.snow.weir.provider;

import com.snow.weir.chat.ChatMessage;
import reactor.core.publisher.Mono;

import java.util.List;

public interface LlmProvider {

    String name();

    Mono<ProviderResult> chat(String model, List<ChatMessage> messages, Double temperature);
}
