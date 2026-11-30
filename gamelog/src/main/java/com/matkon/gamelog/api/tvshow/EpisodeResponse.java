package com.matkon.gamelog.api.tvshow;

import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

public record EpisodeResponse(int episodeNumber, String name, @Nullable String overview, @Nullable LocalDate airDate,
                              @Nullable Integer runtime, @Nullable String stillPath, double voteAverage,
                              @Nullable String episodeType) {
}
