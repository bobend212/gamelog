package com.matkon.gamelog.infrastructure.movie.sync;

import com.matkon.gamelog.domain.common.sync.FieldDifference;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.sync.MovieFieldSyncStrategy;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public class MovieVodProvidersSyncStrategy implements MovieFieldSyncStrategy {
    @Override
    public Optional<FieldDifference> syncField(Movie localMovie, Movie latestData) {
        Set<String> oldProviders = localMovie.getVodProviders().stream()
                .map(this::extractProviderName).collect(Collectors.toSet());

        Set<String> newProviders = latestData.getVodProviders().stream()
                .map(this::extractProviderName).collect(Collectors.toSet());

        if (!oldProviders.equals(newProviders)) {
            FieldDifference diff = FieldDifference
                    .builder()
                    .title(latestData.getTitle())
                    .fieldName("VOD Providers")
                    .oldValue(String.valueOf(oldProviders))
                    .newValue(String.valueOf(newProviders))
                    .build();

            localMovie.setVodProviders(latestData.getVodProviders());

            return Optional.of(diff);
        }

        return Optional.empty();
    }

    private String extractProviderName(String provider) {
        String[] parts = provider.split(";", 2);
        return parts.length > 1 ? parts[1] : parts[0];
    }
}