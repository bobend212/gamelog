package com.matkon.gamelog.domain.common.sync;

import com.matkon.gamelog.domain.common.model.VodProvider;

import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class VodProvidersSync {

    private VodProvidersSync() {
    }

    public static <T> FieldSync<T, Set<VodProvider>> field(Function<T, Set<VodProvider>> getter,
                                                           BiConsumer<T, Set<VodProvider>> setter) {
        return new FieldSync<>(
                "VOD Providers",
                getter,
                setter,
                providers -> String.valueOf(providers.stream().map(VodProvider::name).sorted().toList()),
                providers -> providers.stream().map(VodProvider::id).collect(Collectors.toSet()));
    }
}
