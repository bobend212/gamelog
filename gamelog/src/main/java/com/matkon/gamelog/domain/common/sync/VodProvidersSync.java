package com.matkon.gamelog.domain.common.sync;

import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class VodProvidersSync {

    private VodProvidersSync() {
    }

    public static <T> FieldSync<T, Set<String>> field(Function<T, Set<String>> getter, BiConsumer<T, Set<String>> setter) {
        return new FieldSync<>(
                "VOD Providers",
                getter,
                setter,
                providers -> String.valueOf(providerNames(providers)),
                VodProvidersSync::providerNames);
    }

    private static Set<String> providerNames(Set<String> providers) {
        return providers.stream()
                .map(VodProvidersSync::extractProviderName)
                .collect(Collectors.toSet());
    }

    private static String extractProviderName(String provider) {
        String[] parts = provider.split(";", 2);
        return parts.length > 1 ? parts[1] : parts[0];
    }
}
