package com.matkon.gamelog.domain.tvshow.service;

import com.matkon.gamelog.common.exception.ItemAlreadyExistsException;
import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.common.ports.out.UserScopePort;
import com.matkon.gamelog.domain.common.sync.FieldDifference;
import com.matkon.gamelog.domain.common.sync.FieldSync;
import com.matkon.gamelog.domain.common.sync.SyncResult;
import com.matkon.gamelog.domain.common.sync.VodProvidersSync;
import com.matkon.gamelog.domain.tvshow.model.Episode;
import com.matkon.gamelog.domain.tvshow.model.ScheduledEpisode;
import com.matkon.gamelog.domain.tvshow.model.Season;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TVShowDetails;
import com.matkon.gamelog.domain.tvshow.model.TVShowSort;
import com.matkon.gamelog.domain.tvshow.model.TVShowStats;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.domain.tvshow.ports.in.DeleteTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetSeasonEpisodesUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetSingleTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetTVShowDetailsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetTVShowProvidersUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetTVShowsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.RateSeasonTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.SaveTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.SearchTVShowsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.SetWatchCountTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.SyncTVShowsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetTVShowStatsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.UpdateTrackingTypeTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.out.TVShowInfoPort;
import com.matkon.gamelog.domain.tvshow.ports.out.TVShowPersistencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TVShowService implements GetTVShowsUseCase, GetSingleTVShowUseCase,
        SearchTVShowsUseCase, SaveTVShowUseCase, DeleteTVShowUseCase, UpdateTrackingTypeTVShowUseCase,
        RateSeasonTVShowUseCase, SetWatchCountTVShowUseCase, SyncTVShowsUseCase, GetTVShowStatsUseCase,
        GetTVShowProvidersUseCase, GetSeasonEpisodesUseCase, GetTVShowDetailsUseCase {

    private static final List<FieldSync<TVShow, ?>> SYNCED_FIELDS = List.of(
            new FieldSync<TVShow, String>("Name", TVShow::getName, TVShow::setName, Function.identity()),
            new FieldSync<TVShow, String>("Original Name", TVShow::getOriginalName, TVShow::setOriginalName, Function.identity()),
            new FieldSync<TVShow, LocalDate>("First Air Date", TVShow::getFirstAirDate, TVShow::setFirstAirDate, String::valueOf),
            new FieldSync<TVShow, Integer>("No. of episodes", TVShow::getNumberOfEpisodes, TVShow::setNumberOfEpisodes, String::valueOf),
            new FieldSync<TVShow, Integer>("No. of seasons", TVShow::getNumberOfSeasons, TVShow::setNumberOfSeasons, String::valueOf),
            new FieldSync<TVShow, String>("Poster", TVShow::getPosterPath, TVShow::setPosterPath, Function.identity()),
            new FieldSync<TVShow, LocalDate>("Last Air Date", TVShow::getLastAirDate, TVShow::setLastAirDate, String::valueOf),
            new FieldSync<TVShow, String>("Status", TVShow::getStatus, TVShow::setStatus, Function.identity()),
            VodProvidersSync.field(TVShow::getVodProviders, TVShow::setVodProviders),
            new FieldSync<TVShow, ScheduledEpisode>("Last aired episode", TVShow::getLastEpisodeToAir,
                    TVShow::setLastEpisodeToAir, TVShowService::formatEpisode),
            new FieldSync<TVShow, ScheduledEpisode>("Next episode to air", TVShow::getNextEpisodeToAir,
                    TVShow::setNextEpisodeToAir, TVShowService::formatEpisode)
    );

    private static final List<FieldSync<Season, ?>> SEASON_SYNCED_FIELDS = List.of(
            new FieldSync<Season, String>("Name", Season::getName, Season::setName, Function.identity()),
            new FieldSync<Season, LocalDate>("Air Date", Season::getAirDate, Season::setAirDate, String::valueOf),
            new FieldSync<Season, Integer>("No. of episodes", Season::getEpisodeCount, Season::setEpisodeCount, String::valueOf)
    );

    private final TVShowPersistencePort tvShowPersistencePort;
    private final TVShowInfoPort tvShowInfoPort;
    private final UserScopePort userScopePort;

    @Override
    public PageResult<TVShow> getAllTVShows(int page, int size, String search, Long provider, boolean subscribed,
                                            TrackingType trackingType, TVShowSort sortBy, SortDirection sortDirection,
                                            ContentLanguage language) {
        return tvShowPersistencePort.findTVShows(page, size, search, provider, subscribed, trackingType, sortBy,
                sortDirection, language);
    }

    @Override
    public List<VodProviderCount> getProviders(TrackingType trackingType) {
        return tvShowPersistencePort.countTVShowsPerProvider(trackingType);
    }

    @Override
    public TVShowStats getStats(Long provider, boolean subscribed) {
        Map<TrackingType, Long> counts = tvShowPersistencePort.countByTrackingType(provider, subscribed);
        return new TVShowStats(
                counts.values().stream().mapToLong(Long::longValue).sum(),
                counts.getOrDefault(TrackingType.WATCHING, 0L),
                counts.getOrDefault(TrackingType.UP_TO_DATE, 0L),
                counts.getOrDefault(TrackingType.COMPLETED, 0L),
                counts.getOrDefault(TrackingType.ON_HOLD, 0L),
                counts.getOrDefault(TrackingType.DROPPED, 0L),
                counts.getOrDefault(TrackingType.WISHLIST, 0L)
        );
    }

    @Override
    @Cacheable(value = "single_tvShow")
    public TVShow getSingleTVShow(Long tvShowId) {
        return tvShowPersistencePort.findById(tvShowId)
                .orElseThrow(() -> tvShowNotFound(tvShowId));
    }

    @Override
    @Cacheable(value = "tv_season_episodes")
    public List<Episode> getSeasonEpisodes(Long tvShowId, int seasonNumber, ContentLanguage language) {
        TVShow tvShow = tvShowPersistencePort.findById(tvShowId)
                .orElseThrow(() -> tvShowNotFound(tvShowId));
        return tvShowInfoPort.getSeasonEpisodes(tvShow.getTmdbId(), seasonNumber, language);
    }

    @Override
    @Cacheable(value = "tv_show_details")
    public TVShowDetails getDetails(Long tvShowId, ContentLanguage language) {
        TVShow tvShow = tvShowPersistencePort.findById(tvShowId)
                .orElseThrow(() -> tvShowNotFound(tvShowId));
        return tvShowInfoPort.getTVShowDetails(tvShow.getTmdbId(), language);
    }

    @Override
    @Cacheable(value = "tv_shows_search_results")
    public List<TVShow> searchTVShows(String query) {
        List<TVShow> results = tvShowInfoPort.searchTVShows(query);
        Map<Long, TVShow> owned = tvShowPersistencePort.findByTmdbIds(results.stream().map(TVShow::getTmdbId).toList()).stream()
                .collect(Collectors.toMap(TVShow::getTmdbId, Function.identity(), (first, second) -> first));
        results.forEach(result -> Optional.ofNullable(owned.get(result.getTmdbId())).ifPresent(local -> {
            result.setId(local.getId());
            result.setTrackingType(local.getTrackingType());
        }));
        return results;
    }

    @Override
    @CacheEvict(value = {"single_tvShow", "tv_shows_search_results"}, allEntries = true)
    public TVShow saveTVShow(Long tmdbId, TrackingType trackingType) {
        if (tvShowPersistencePort.existsByTmdbId(tmdbId)) {
            throw new ItemAlreadyExistsException(tmdbId);
        }

        TVShow tvShow = Optional.ofNullable(tvShowInfoPort.getSaveTVShowDetails(tmdbId))
                .orElseThrow(() -> new ItemNotFoundException(
                        "TV Show with ID '%s' not found in external API".formatted(tmdbId)));

        tvShow.setTrackingType(trackingType);
        tvShow.setUpdatedAt(OffsetDateTime.now());
        tvShow.setSeasons(trackingType == TrackingType.WISHLIST
                ? new LinkedHashSet<>()
                : tvShow.getSeasons().stream()
                .filter(season -> !isSpecialOrEmpty(season))
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        if (trackingType == TrackingType.COMPLETED) {
            LocalDate today = LocalDate.now();
            tvShow.getSeasons().forEach(season -> season.setWatchedCount(tvShow.airedEpisodeCount(season, today)));
        }

        return tvShowPersistencePort.save(tvShow);
    }

    @Override
    @CacheEvict(value = {"single_tvShow", "tv_shows_search_results"}, allEntries = true)
    public void deleteTVShow(Long tvShowId) {
        if (!tvShowPersistencePort.existsById(tvShowId)) {
            throw tvShowNotFound(tvShowId);
        }
        tvShowPersistencePort.deleteById(tvShowId);
    }

    @Override
    @CacheEvict(value = {"single_tvShow", "tv_shows_search_results"}, allEntries = true)
    public void updateTrackingType(Long tvShowId, TrackingType trackingType) {
        TVShow tvShow = tvShowPersistencePort.findById(tvShowId)
                .orElseThrow(() -> tvShowNotFound(tvShowId));

        if (tvShow.getTrackingType() == TrackingType.WISHLIST && trackingType != TrackingType.WISHLIST) {
            TVShow latestData = tvShowInfoPort.getSaveTVShowDetails(tvShow.getTmdbId());
            if (!syncTVShow(tvShow, latestData, true).isEmpty()) {
                tvShowPersistencePort.updateSyncedData(tvShow);
            }
        }
        tvShowPersistencePort.updateTrackingType(tvShowId, trackingType);
        if (trackingType == TrackingType.COMPLETED) {
            LocalDate today = LocalDate.now();
            tvShowPersistencePort.setWatchedCounts(tvShowId, tvShow.getSeasons().stream()
                    .collect(Collectors.toMap(Season::getSeasonNumber,
                            season -> Math.max(season.getWatchedCount(), tvShow.airedEpisodeCount(season, today)))));
        }
    }

    @Override
    @CacheEvict(value = "single_tvShow", allEntries = true)
    public void rateSeason(Long seasonId, Double rating) {
        findExistingSeason(seasonId);
        tvShowPersistencePort.updateSeasonRating(seasonId, rating);
    }

    @Override
    @CacheEvict(value = "single_tvShow", allEntries = true)
    public void setWatchedCount(Long seasonId, Integer watchedCount) {
        Season season = findExistingSeason(seasonId);
        int newWatchedCount = Objects.requireNonNullElseGet(watchedCount, () -> season.getWatchedCount() + 1);

        if (newWatchedCount < 0 || newWatchedCount > season.getEpisodeCount()) {
            throw new IllegalArgumentException(
                    "Watched count must be between 0 and %d".formatted(season.getEpisodeCount()));
        }
        tvShowPersistencePort.updateSeasonWatchedCount(seasonId, newWatchedCount);
    }

    @Override
    @CacheEvict(value = "single_tvShow", allEntries = true)
    public SyncResult syncTVShowsByTrackingType(TrackingType trackingType) {
        return userScopePort.acrossAllUsers(() -> syncTVShows(tvShowPersistencePort.findByTrackingType(trackingType)));
    }

    @Override
    @CacheEvict(value = "single_tvShow", allEntries = true)
    public SyncResult syncAllTVShows() {
        return userScopePort.acrossAllUsers(() -> syncTVShows(tvShowPersistencePort.findAll()));
    }

    private SyncResult syncTVShows(List<TVShow> tvShows) {
        Map<Long, TVShow> latestDataByTmdbId = tvShowInfoPort.getTVShowsDetails(
                tvShows.stream().map(TVShow::getTmdbId).toList());

        int updatedCount = 0;
        List<FieldDifference> changes = new ArrayList<>();
        for (TVShow localTVShow : tvShows) {
            TVShow latestData = latestDataByTmdbId.get(localTVShow.getTmdbId());
            if (latestData == null) continue;

            List<FieldDifference> tvShowChanges = syncTVShow(localTVShow, latestData,
                    localTVShow.getTrackingType() != TrackingType.WISHLIST);

            if (!tvShowChanges.isEmpty()) {
                tvShowPersistencePort.updateSyncedData(localTVShow);
                changes.addAll(tvShowChanges);
                updatedCount++;
            }
        }

        return new SyncResult(tvShows.size(), updatedCount, changes);
    }

    private List<FieldDifference> syncTVShow(TVShow localTVShow, TVShow latestData, boolean includeSeasons) {
        List<FieldDifference> changes = SYNCED_FIELDS.stream()
                .map(field -> field.sync(localTVShow, latestData, latestData.getName()))
                .flatMap(Optional::stream)
                .collect(Collectors.toCollection(ArrayList::new));

        if (includeSeasons) {
            changes.addAll(syncSeasons(localTVShow, latestData.getSeasons()));
        }
        return changes;
    }

    private List<FieldDifference> syncSeasons(TVShow localTVShow, Set<Season> apiSeasons) {
        List<FieldDifference> changes = new ArrayList<>();
        Map<Integer, Season> existingSeasons = localTVShow.getSeasons().stream()
                .collect(Collectors.toMap(Season::getSeasonNumber, Function.identity()));

        for (Season apiSeason : apiSeasons) {
            if (isSpecialOrEmpty(apiSeason)) continue;

            Season existingSeason = existingSeasons.get(apiSeason.getSeasonNumber());
            if (existingSeason != null) {
                String title = localTVShow.getName() + " - Season: " + existingSeason.getSeasonNumber();
                SEASON_SYNCED_FIELDS.stream()
                        .map(field -> field.sync(existingSeason, apiSeason, title))
                        .flatMap(Optional::stream)
                        .forEach(changes::add);
                if (existingSeason.getWatchedCount() > existingSeason.getEpisodeCount()) {
                    changes.add(FieldDifference.builder()
                            .title(title)
                            .fieldName("Watched")
                            .oldValue(String.valueOf(existingSeason.getWatchedCount()))
                            .newValue(String.valueOf(existingSeason.getEpisodeCount()))
                            .build());
                    existingSeason.setWatchedCount(existingSeason.getEpisodeCount());
                }
            } else {
                localTVShow.getSeasons().add(apiSeason);
                changes.add(FieldDifference.builder()
                        .title(localTVShow.getName() + " - New Season")
                        .fieldName("Season " + apiSeason.getSeasonNumber())
                        .oldValue("")
                        .newValue(String.valueOf(apiSeason.getSeasonNumber()))
                        .build());
            }
        }

        return changes;
    }

    private Season findExistingSeason(Long seasonId) {
        return tvShowPersistencePort.findSeasonById(seasonId)
                .orElseThrow(() -> new ItemNotFoundException("Season with ID '%s' not found in the database".formatted(seasonId)));
    }

    private static String formatEpisode(ScheduledEpisode episode) {
        return episode == null ? "" : "S%02dE%02d (%s)".formatted(
                episode.seasonNumber(), episode.episodeNumber(), episode.airDate());
    }

    private static boolean isSpecialOrEmpty(Season season) {
        return season.getSeasonNumber() == 0 || season.getEpisodeCount() == 0;
    }

    private static ItemNotFoundException tvShowNotFound(Long tvShowId) {
        return new ItemNotFoundException("TV Show with ID '%s' not found in the database".formatted(tvShowId));
    }
}
