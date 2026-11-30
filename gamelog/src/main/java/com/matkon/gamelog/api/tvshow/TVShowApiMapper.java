package com.matkon.gamelog.api.tvshow;

import com.matkon.gamelog.api.common.VodProviderCountResponse;
import com.matkon.gamelog.api.common.VodProviderResponse;
import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.tvshow.model.Episode;
import com.matkon.gamelog.domain.tvshow.model.NextEpisode;
import com.matkon.gamelog.domain.tvshow.model.Season;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TVShowDetails;
import com.matkon.gamelog.domain.tvshow.model.TVShowStats;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.time.LocalDate;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring", imports = LocalDate.class)
public interface TVShowApiMapper {

    @Mapping(target = "numberOfEpisodes", expression = "java(tvShow.totalEpisodes())")
    @Mapping(target = "totalWatchedEpisodes", expression = "java(tvShow.watchedEpisodes())")
    @Mapping(target = "airedEpisodes", expression = "java(tvShow.airedEpisodes(LocalDate.now()))")
    @Mapping(target = "percentageProgress", expression = "java(getPercentageProgress(tvShow))")
    @Mapping(target = "ratingOverall", expression = "java(getRatingOverall(tvShow))")
    @Mapping(target = "nextEpisode", expression = "java(getNextEpisode(tvShow))")
    @Mapping(target = "nextEpisodeAired", expression = "java(isNextEpisodeAired(tvShow))")
    @Mapping(target = "nextEpisodeAirDate", expression = "java(getNextEpisodeAirDate(tvShow))")
    TVShowListResponse mapTVShowToTVShowListResponse(TVShow tvShow);

    @Mapping(target = "numberOfEpisodes", expression = "java(tvShow.totalEpisodes())")
    @Mapping(target = "totalWatchedEpisodes", expression = "java(tvShow.watchedEpisodes())")
    @Mapping(target = "airedEpisodes", expression = "java(tvShow.airedEpisodes(LocalDate.now()))")
    @Mapping(target = "percentageProgress", expression = "java(getPercentageProgress(tvShow))")
    @Mapping(target = "ratingOverall", expression = "java(getRatingOverall(tvShow))")
    @Mapping(target = "nextEpisode", expression = "java(getNextEpisode(tvShow))")
    @Mapping(target = "nextEpisodeAired", expression = "java(isNextEpisodeAired(tvShow))")
    @Mapping(target = "nextEpisodeAirDate", expression = "java(getNextEpisodeAirDate(tvShow))")
    TVShowResponse mapTVShowToTVShowResponse(TVShow tvShow);

    @Mapping(target = "airedEpisodeCount", ignore = true)
    SeasonResponse mapSeasonToSeasonResponse(Season season);

    @Mapping(target = "libraryId", source = "id")
    @Mapping(target = "libraryTrackingType", source = "trackingType")
    TVShowSearchResponse mapTVShowToTVShowSearchResponse(TVShow tvShow);

    TVShowStatsResponse mapTVShowStatsToTVShowStatsResponse(TVShowStats stats);

    VodProviderResponse mapVodProviderToVodProviderResponse(VodProvider provider);

    VodProviderCountResponse mapVodProviderCountToVodProviderCountResponse(VodProviderCount count);

    EpisodeResponse mapEpisodeToEpisodeResponse(Episode episode);

    TVShowDetailsResponse mapTVShowDetailsToTVShowDetailsResponse(TVShowDetails details);

    @AfterMapping
    default void fillAiredEpisodeCounts(TVShow tvShow, @MappingTarget TVShowResponse dto) {
        LocalDate today = LocalDate.now();
        Map<Integer, Season> seasons = tvShow.getSeasons().stream()
                .collect(Collectors.toMap(Season::getSeasonNumber, Function.identity()));
        dto.getSeasons().forEach(season ->
                season.setAiredEpisodeCount(tvShow.airedEpisodeCount(seasons.get(season.getSeasonNumber()), today)));
    }

    default int getPercentageProgress(TVShow tvShow) {
        int totalEpisodes = tvShow.totalEpisodes();
        return totalEpisodes > 0 ? (int) Math.round(tvShow.watchedEpisodes() * 100.0 / totalEpisodes) : 0;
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
        return tvShow.nextEpisode(LocalDate.now())
                .map(next -> String.format("S%02d:E%02d", next.seasonNumber(), next.episodeNumber()))
                .orElse(null);
    }

    default boolean isNextEpisodeAired(TVShow tvShow) {
        return tvShow.nextEpisode(LocalDate.now()).map(NextEpisode::aired).orElse(false);
    }

    default LocalDate getNextEpisodeAirDate(TVShow tvShow) {
        return tvShow.nextEpisode(LocalDate.now()).map(NextEpisode::airDate).orElse(null);
    }
}
