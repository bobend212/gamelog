package com.matkon.gamelog.api.tvshow;

import com.matkon.gamelog.api.common.VodProviderResponse;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.HashSet;
import java.util.Set;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class TVShowResponse {

    private Long id;
    private Long tmdbId;
    private String name;
    private String originalName;
    private @Nullable LocalDate firstAirDate;
    private int numberOfEpisodes;
    private int numberOfSeasons;
    private @Nullable String posterPath;
    private @Nullable LocalDate lastAirDate;
    private @Nullable String status;
    private TrackingType trackingType;
    private Set<SeasonResponse> seasons = new HashSet<>();
    private int totalWatchedEpisodes;
    private int airedEpisodes;
    private int percentageProgress;
    private @Nullable Double ratingOverall;
    private OffsetDateTime updatedAt;
    private @Nullable String nextEpisode;
    private boolean nextEpisodeAired;
    private @Nullable LocalDate nextEpisodeAirDate;
    private Set<VodProviderResponse> vodProviders = new HashSet<>();
}