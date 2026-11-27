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
public class TVShowListResponse {

    private Long id;
    private Long tmdbId;
    private String name;
    private @Nullable LocalDate firstAirDate;
    private int numberOfEpisodes;
    private int numberOfSeasons;
    private @Nullable String posterPath;
    private @Nullable LocalDate lastAirDate;
    private @Nullable String status;
    private TrackingType trackingType;
    private int totalWatchedEpisodes;
    private int percentageProgress;
    private @Nullable Double ratingOverall;
    private OffsetDateTime updatedAt;
    private @Nullable String nextEpisode;
    private @Nullable LocalDate nextEpisodeSeasonAirDate;
    private Set<VodProviderResponse> vodProviders = new HashSet<>();
}