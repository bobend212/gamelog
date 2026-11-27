package com.matkon.gamelog.api.tvshow;

import com.matkon.gamelog.api.common.VodProviderCountResponse;
import com.matkon.gamelog.api.common.VodProviderResponse;
import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.tvshow.model.Season;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TVShowStats;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;
import java.util.OptionalDouble;

@Mapper(componentModel = "spring")
public interface TVShowApiMapper {

    @Mapping(target = "totalWatchedEpisodes", expression = "java(getTotalWatched(tvShow))")
    @Mapping(target = "ratingOverall", expression = "java(getRatingOverall(tvShow))")
    @Mapping(target = "nextEpisode", expression = "java(getNextEpisode(tvShow))")
    @Mapping(target = "nextEpisodeSeasonAirDate", expression = "java(getNextEpisodeSeasonAirDate(tvShow))")
    TVShowListResponse mapTVShowToTVShowListResponse(TVShow tvShow);

    @Mapping(target = "totalWatchedEpisodes", expression = "java(getTotalWatched(tvShow))")
    @Mapping(target = "ratingOverall", expression = "java(getRatingOverall(tvShow))")
    @Mapping(target = "nextEpisode", expression = "java(getNextEpisode(tvShow))")
    TVShowResponse mapTVShowToTVShowResponse(TVShow tvShow);

    @Mapping(target = "libraryId", source = "id")
    @Mapping(target = "libraryTrackingType", source = "trackingType")
    TVShowSearchResponse mapTVShowToTVShowSearchResponse(TVShow tvShow);

    TVShowStatsResponse mapTVShowStatsToTVShowStatsResponse(TVShowStats stats);

    VodProviderResponse mapVodProviderToVodProviderResponse(VodProvider provider);

    VodProviderCountResponse mapVodProviderCountToVodProviderCountResponse(VodProviderCount count);

    default int getTotalWatched(TVShow tvShow) {
        int totalWatched = 0;
        if (tvShow.getSeasons() != null) {
            for (Season season : tvShow.getSeasons()) {
                totalWatched += season.getWatchedCount();
            }
        }
        return totalWatched;
    }

    default int getPercentageProgress(int numberOfEpisodes, int totalWatchedEpisodes) {
        int percentageProgress = 0;
        if (numberOfEpisodes > 0) {
            percentageProgress = (int) Math.round((totalWatchedEpisodes * 100.0) / numberOfEpisodes);
        }
        return percentageProgress;
    }

    @AfterMapping
    default void calculatePercentageProgress(@MappingTarget TVShowResponse dto) {
        int calculatedProgress = getPercentageProgress(dto.getNumberOfEpisodes(), dto.getTotalWatchedEpisodes());
        dto.setPercentageProgress(calculatedProgress);
    }

    @AfterMapping
    default void calculatePercentageProgressList(@MappingTarget TVShowListResponse dto) {
        int calculatedProgress = getPercentageProgress(dto.getNumberOfEpisodes(), dto.getTotalWatchedEpisodes());
        dto.setPercentageProgress(calculatedProgress);
    }

    default Double getRatingOverall(TVShow tvShow) {
        if (tvShow.getSeasons() != null && !tvShow.getSeasons().isEmpty()) {
            OptionalDouble avgRating = tvShow.getSeasons().stream()
                    .filter(s -> s.getRating() != null)
                    .mapToDouble(Season::getRating)
                    .average();
            return avgRating.isPresent() ? Math.round(avgRating.getAsDouble() * 10) / 10.0 : null;
        } else {
            return null;
        }
    }

    default String getNextEpisode(TVShow tvShow) {
        return findNextEpisodeSeason(tvShow)
                .map(season -> String.format("S%02d:E%02d", season.getSeasonNumber(), season.getWatchedCount() + 1))
                .orElse(null);
    }

    default LocalDate getNextEpisodeSeasonAirDate(TVShow tvShow) {
        return findNextEpisodeSeason(tvShow).map(Season::getAirDate).orElse(null);
    }

    private Optional<Season> findNextEpisodeSeason(TVShow tvShow) {
        if (tvShow.getSeasons() == null) {
            return Optional.empty();
        }
        return tvShow.getSeasons().stream()
                .filter(season -> season.getWatchedCount() < season.getEpisodeCount())
                .min(Comparator.comparingInt(Season::getSeasonNumber));
    }
}