package com.matkon.gamelog.api.tvshow;

import org.jspecify.annotations.Nullable;

import java.util.List;

public record TVShowDetailsResponse(@Nullable String overview, @Nullable String trailerKey, List<String> backdrops) {
}
