package com.matkon.gamelog.domain.common.model;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record VodProvider(String name, String logoPath, long count) {

    public static List<VodProvider> fromCounts(Map<String, Long> countsPerProvider) {
        Map<String, VodProvider> providersByName = new HashMap<>();
        countsPerProvider.forEach((provider, count) -> {
            String[] parts = provider.split(";", 2);
            VodProvider counted = parts.length > 1
                    ? new VodProvider(parts[1], parts[0], count)
                    : new VodProvider(parts[0], null, count);
            providersByName.merge(counted.name(), counted, (first, second) -> new VodProvider(
                    first.name(),
                    first.logoPath() != null ? first.logoPath() : second.logoPath(),
                    first.count() + second.count()));
        });
        return providersByName.values().stream()
                .sorted(Comparator.comparingLong(VodProvider::count).reversed()
                        .thenComparing(VodProvider::name))
                .toList();
    }
}
