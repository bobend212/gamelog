package com.matkon.gamelog.domain.tvshow.model;

import com.matkon.gamelog.domain.common.model.VodProvider;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.Optional;
import java.util.Set;

@Builder
@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
public class TVShow {

    private Long id;
    private Long tmdbId;
    private String name;
    private String originalName;
    private LocalDate firstAirDate;
    private int numberOfEpisodes;
    private int numberOfSeasons;
    private String posterPath;
    private LocalDate lastAirDate;
    private String status;
    private OffsetDateTime updatedAt;
    private TrackingType trackingType;
    private Set<Season> seasons;
    private Set<VodProvider> vodProviders;
    private ScheduledEpisode lastEpisodeToAir;
    private ScheduledEpisode nextEpisodeToAir;

    public int totalEpisodes() {
        return seasons == null || seasons.isEmpty()
                ? numberOfEpisodes
                : seasons.stream().mapToInt(Season::getEpisodeCount).sum();
    }

    public int watchedEpisodes() {
        return seasons == null ? 0 : seasons.stream().mapToInt(Season::getWatchedCount).sum();
    }

    public int airedEpisodes(LocalDate today) {
        return seasons == null ? 0 : seasons.stream().mapToInt(season -> airedEpisodeCount(season, today)).sum();
    }

    public int airedEpisodeCount(Season season, LocalDate today) {
        if (lastEpisodeToAir == null) {
            return season.getAirDate() != null && !season.getAirDate().isAfter(today) ? season.getEpisodeCount() : 0;
        }
        int aired = airedUpTo(lastEpisodeToAir, season);
        if (nextEpisodeToAir != null && nextEpisodeToAir.airDate() != null && !nextEpisodeToAir.airDate().isAfter(today)) {
            aired = Math.max(aired, airedUpTo(nextEpisodeToAir, season));
        }
        return aired;
    }

    public Optional<NextEpisode> nextEpisode(LocalDate today) {
        if (seasons == null) {
            return Optional.empty();
        }
        return seasons.stream()
                .filter(season -> season.getWatchedCount() < season.getEpisodeCount())
                .min(Comparator.comparingInt(Season::getSeasonNumber))
                .map(season -> {
                    int episodeNumber = season.getWatchedCount() + 1;
                    boolean aired = episodeNumber <= airedEpisodeCount(season, today);
                    return new NextEpisode(season.getSeasonNumber(), episodeNumber, aired,
                            aired ? null : airDateOf(season, episodeNumber, today));
                });
    }

    private LocalDate airDateOf(Season season, int episodeNumber, LocalDate today) {
        if (nextEpisodeToAir != null && nextEpisodeToAir.seasonNumber() == season.getSeasonNumber()
                && nextEpisodeToAir.episodeNumber() == episodeNumber) {
            return nextEpisodeToAir.airDate();
        }
        return episodeNumber == 1 && season.getAirDate() != null && season.getAirDate().isAfter(today)
                ? season.getAirDate()
                : null;
    }

    private static int airedUpTo(ScheduledEpisode episode, Season season) {
        if (season.getSeasonNumber() < episode.seasonNumber()) {
            return season.getEpisodeCount();
        }
        if (season.getSeasonNumber() == episode.seasonNumber()) {
            return Math.min(episode.episodeNumber(), season.getEpisodeCount());
        }
        return 0;
    }
}