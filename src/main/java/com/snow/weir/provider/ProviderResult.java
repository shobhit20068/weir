package com.snow.weir.provider;

public class ProviderResult {

    private final String content;
    private final int promptTokens;
    private final int completionTokens;

    public ProviderResult(String content, int promptTokens, int completionTokens) {
        this.content = content;
        this.promptTokens = promptTokens;
        this.completionTokens = completionTokens;
    }

    public String getContent() {
        return content;
    }

    public int getPromptTokens() {
        return promptTokens;
    }

    public int getCompletionTokens() {
        return completionTokens;
    }
}
