package com.snow.weir.usage;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;

@Component
public class PricingTable {

    private record Rate(BigDecimal inputPer1k, BigDecimal outputPer1k) {}

    private static final Rate FREE = new Rate(BigDecimal.ZERO, BigDecimal.ZERO);

    // Approximate list pricing, $ per 1K tokens. Drifts as providers change rates —
    // this is for relative cost tracking, not billing-grade accuracy.
    private static final Map<String, Rate> RATES = Map.of(
            "openai/gpt-4o", new Rate(new BigDecimal("0.0025"), new BigDecimal("0.01")),
            "openai/gpt-4o-mini", new Rate(new BigDecimal("0.00015"), new BigDecimal("0.0006")),
            "anthropic/claude-3-5-sonnet", new Rate(new BigDecimal("0.003"), new BigDecimal("0.015")),
            "anthropic/claude-3-5-haiku", new Rate(new BigDecimal("0.0008"), new BigDecimal("0.004"))
    );

    public BigDecimal cost(String providerName, String bareModel, int promptTokens, int completionTokens) {
        if ("ollama".equals(providerName)) {
            return BigDecimal.ZERO;
        }

        Rate rate = RATES.getOrDefault(providerName + "/" + bareModel, FREE);

        BigDecimal inputCost = rate.inputPer1k()
                .multiply(BigDecimal.valueOf(promptTokens))
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);
        BigDecimal outputCost = rate.outputPer1k()
                .multiply(BigDecimal.valueOf(completionTokens))
                .divide(BigDecimal.valueOf(1000), 6, RoundingMode.HALF_UP);

        return inputCost.add(outputCost);
    }
}
