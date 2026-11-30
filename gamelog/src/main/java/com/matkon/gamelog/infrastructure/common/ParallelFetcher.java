package com.matkon.gamelog.infrastructure.common;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

public final class ParallelFetcher {

    private static final int PARALLELISM = 8;

    private ParallelFetcher() {
    }

    public static <K, V> Map<K, V> fetchAll(Collection<K> keys, Function<K, V> fetcher) {
        try (ExecutorService executor = Executors.newFixedThreadPool(PARALLELISM)) {
            Map<K, CompletableFuture<V>> futures = new LinkedHashMap<>();
            for (K key : keys) {
                futures.putIfAbsent(key, CompletableFuture.supplyAsync(() -> fetcher.apply(key), executor));
            }

            Map<K, V> results = new HashMap<>();
            futures.forEach((key, future) -> results.put(key, join(future)));
            return results;
        }
    }

    private static <V> V join(CompletableFuture<V> future) {
        try {
            return future.join();
        } catch (CompletionException exception) {
            if (exception.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw exception;
        }
    }
}
