package com.matkon.gamelog.domain.tvshow.ports.out;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.tvshow.model.Season;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TVShowSort;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface TVShowPersistencePort {

    PageResult<TVShow> findTVShows(int page, int size, String search, Long provider, boolean subscribed,
                                   TrackingType trackingType, TVShowSort sortBy, SortDirection sortDirection,
                                   ContentLanguage language);

    Optional<TVShow> findById(Long id);

    List<TVShow> findByTrackingType(TrackingType trackingType);

    List<TVShow> findAll();

    List<TVShow> findByTmdbIds(List<Long> tmdbIds);

    boolean existsById(Long id);

    boolean existsByTmdbId(Long tmdbId);

    TVShow save(TVShow tvShow);

    void deleteById(Long id);

    void updateTrackingType(Long id, TrackingType trackingType);

    void setWatchedCounts(Long id, Map<Integer, Integer> watchedBySeasonNumber);

    Map<TrackingType, Long> countByTrackingType(Long provider, boolean subscribed);

    List<VodProviderCount> countTVShowsPerProvider(TrackingType trackingType);

    Optional<Season> findSeasonById(Long seasonId);

    void updateSeasonRating(Long seasonId, Double rating);

    void updateSeasonWatchedCount(Long seasonId, int watchedCount);

    void updateSyncedData(TVShow tvShow);
}
