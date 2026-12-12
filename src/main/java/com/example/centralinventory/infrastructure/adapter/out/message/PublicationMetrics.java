package com.example.centralinventory.infrastructure.adapter.out.message;

import com.example.centralinventory.application.port.out.PublicationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.event.Level;

import java.util.HashMap;
import java.util.LongSummaryStatistics;
import java.util.Map;

@Slf4j
final class PublicationMetrics {

    private final Map<String, LongSummaryStatistics> totals = new HashMap<>();

    void record(long duration, PublicationException error, String correlationId) {
        String outcome = error == null ? "SUCCESS" : error.reason().name();
        long count;
        long total;
        synchronized (totals) {
            var stats = totals.computeIfAbsent(outcome, key -> new LongSummaryStatistics());
            stats.accept(duration);
            count = stats.getCount();
            total = stats.getSum();
        }

        Level level = error == null ? Level.INFO : switch (error.reason()) {
            case INTERNAL -> Level.ERROR;
            case TIMEOUT, UNAVAILABLE -> Level.WARN;
        };
        var entry = log.atLevel(level);
        if (error != null) {
            entry.setCause(error.getCause());
        }
        if (correlationId != null) {
            entry.addKeyValue("correlationId", correlationId);
        }
        entry.log("inventory.publication outcome={} count={} durationNs={} totalDurationNs={}",
                outcome, count, duration, total);
    }
}
