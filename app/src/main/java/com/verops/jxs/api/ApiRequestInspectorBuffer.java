package com.verops.jxs.api;

import com.verops.jxs.model.AppModels;
import com.verops.jxs.utility.LogRedactor;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

public class ApiRequestInspectorBuffer {
    private static final int MAX_ENTRIES = 120;
    private final LinkedList<AppModels.ApiLogEntry> entries = new LinkedList<>();
    private String lastRateLimitLimit = "—";
    private String lastRateLimitRemaining = "—";
    private String lastRateLimitReset = "—";

    public synchronized void record(String method, String endpoint, int statusCode,
                                    long durationMs, String limit, String remaining, String reset, String summary) {
        if (limit != null && !limit.isEmpty()) lastRateLimitLimit = limit;
        if (remaining != null && !remaining.isEmpty()) lastRateLimitRemaining = remaining;
        if (reset != null && !reset.isEmpty()) lastRateLimitReset = reset;

        entries.addFirst(new AppModels.ApiLogEntry(
                System.currentTimeMillis(),
                method,
                LogRedactor.redact(endpoint),
                statusCode,
                durationMs,
                remaining != null ? remaining : "—",
                reset != null ? reset : "—",
                LogRedactor.redact(summary)
        ));
        while (entries.size() > MAX_ENTRIES) {
            entries.removeLast();
        }
    }

    public synchronized List<AppModels.ApiLogEntry> getEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public synchronized void clear() {
        entries.clear();
    }

    public synchronized String getRateLimitSummary() {
        return "Remaining: " + lastRateLimitRemaining + " / " + lastRateLimitLimit;
    }
}
