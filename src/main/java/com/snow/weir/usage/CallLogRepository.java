package com.snow.weir.usage;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface CallLogRepository extends ReactiveCrudRepository<CallLog, Long> {
}
