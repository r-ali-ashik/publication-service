package com.embl.service;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import com.embl.component.GrantClient;
import com.embl.config.AppProperties;
import com.embl.dto.grant.GrantsSearchResult;

@Service
public class GrantService {

    private final GrantClient grantClient;
    private final ThreadPoolTaskExecutor executor;
    private final long timeoutMs;

    public GrantService(
            GrantClient grantClient,
            @Qualifier("grantApiExecutor") ThreadPoolTaskExecutor executor,
            AppProperties appProperties
    ) {
        this.grantClient = grantClient;
        this.executor = executor;
        this.timeoutMs = appProperties.getEuropePmc().getGrantApi().getTimeoutMs();
    }

    public Map<String, GrantsSearchResult> fetchAll(Collection<String> grantIds) {
        Map<String, GrantsSearchResult> results = new LinkedHashMap<>();
        if (grantIds == null || grantIds.isEmpty()) {
            return results;
        }
        Map<String, CompletableFuture<GrantsSearchResult>> futures = new LinkedHashMap<>();
        for (String grantId : grantIds) {
            futures.put(grantId, CompletableFuture
                    .supplyAsync(() -> grantClient.search(grantId), executor)
                    .orTimeout(timeoutMs, TimeUnit.MILLISECONDS));
        }
        try {
            CompletableFuture.allOf(futures.values().toArray(CompletableFuture[]::new)).join();
        } catch (CompletionException ex) {
            Throwable cause = ex.getCause() == null ? ex : ex.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw ex;
        }
        futures.forEach((grantId, future) -> {
            GrantsSearchResult result = future.join();
            results.put(grantId, result != null ? result : new GrantsSearchResult());
        });
        return results;
    }
}
