package com.snow.weir.usage;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@Slf4j
@Service
public class UsageLogService {

    private final CallLogRepository repository;
    private final PricingTable pricingTable;

    public UsageLogService(CallLogRepository repository, PricingTable pricingTable) {
        this.repository = repository;
        this.pricingTable = pricingTable;
    }

    public Mono<Void> record(String providerName, String bareModel, int promptTokens, int completionTokens,
                              long latencyMs, String status) {
        BigDecimal cost = pricingTable.cost(providerName, bareModel, promptTokens, completionTokens);
        CallLog callLog = new CallLog(providerName, bareModel, promptTokens, completionTokens, cost, latencyMs, status);

        // Usage logging is best-effort — a Postgres hiccup must never fail the caller's chat response.
        return repository.save(callLog)
                .doOnError(error -> log.warn("Failed to persist call log for {}/{}: {}", providerName, bareModel, error.getMessage()))
                .onErrorResume(error -> Mono.empty())
                .then();
    }
}
