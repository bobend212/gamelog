package com.matkon.gamelog.domain.common.sync;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;

public record FieldSync<T, V>(
        String fieldName,
        Function<T, V> getter,
        BiConsumer<T, V> setter,
        Function<V, String> formatter,
        Function<V, ?> comparisonKey
) {

    public FieldSync(String fieldName, Function<T, V> getter, BiConsumer<T, V> setter, Function<V, String> formatter) {
        this(fieldName, getter, setter, formatter, Function.identity());
    }

    public Optional<FieldDifference> sync(T local, T latest, String title) {
        V oldValue = getter.apply(local);
        V newValue = getter.apply(latest);
        if (Objects.equals(comparisonKey.apply(oldValue), comparisonKey.apply(newValue))) {
            return Optional.empty();
        }

        setter.accept(local, newValue);
        return Optional.of(FieldDifference.builder()
                .title(title)
                .fieldName(fieldName)
                .oldValue(formatter.apply(oldValue))
                .newValue(formatter.apply(newValue))
                .build());
    }
}
