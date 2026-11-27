package com.matkon.gamelog.infrastructure.tvshow.database;

import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.tvshow.model.Season;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.domain.tvshow.ports.out.TVShowPersistencePort;
import com.matkon.gamelog.infrastructure.common.PageResults;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class TVShowPersistencePortImpl implements TVShowPersistencePort {

    private final TVShowJpaRepository tvShowJpaRepository;
    private final SeasonJpaRepository seasonJpaRepository;
    private final TVShowMapper tvShowMapper;

    @Override
    @Transactional(readOnly = true)
    public PageResult<TVShow> findTVShows(int page, int size, String search, String provider, TrackingType trackingType) {
        return PageResults.from(
                tvShowJpaRepository.findTVShows(search, provider, trackingType,
                        PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt"))),
                tvShowMapper::mapTVShowEntityToTVShow);
    }

    @Override
    public Optional<TVShow> findById(Long id) {
        return tvShowJpaRepository.findById(id).map(tvShowMapper::mapTVShowEntityToTVShow);
    }

    @Override
    public List<TVShow> findByTrackingType(TrackingType trackingType) {
        return tvShowJpaRepository.findByTrackingType(trackingType).stream()
                .map(tvShowMapper::mapTVShowEntityToTVShow)
                .toList();
    }

    @Override
    public List<TVShow> findAll() {
        return tvShowJpaRepository.findAllWithSeasonsBy().stream()
                .map(tvShowMapper::mapTVShowEntityToTVShow)
                .toList();
    }

    @Override
    public List<TVShow> findByTmdbIds(List<Long> tmdbIds) {
        return tvShowJpaRepository.findByTmdbIdIn(tmdbIds).stream()
                .map(tvShowMapper::mapTVShowEntityToTVShow)
                .toList();
    }

    @Override
    public boolean existsById(Long id) {
        return tvShowJpaRepository.existsById(id);
    }

    @Override
    public boolean existsByTmdbId(Long tmdbId) {
        return tvShowJpaRepository.existsByTmdbId(tmdbId);
    }

    @Override
    @Transactional
    public TVShow save(TVShow tvShow) {
        TVShowEntity tvShowEntity = tvShowMapper.mapTVShowToTVShowEntity(tvShow);
        tvShow.getSeasons().forEach(season -> tvShowEntity.addSeason(tvShowMapper.mapSeasonToSeasonEntity(season)));
        return tvShowMapper.mapTVShowEntityToTVShow(tvShowJpaRepository.save(tvShowEntity));
    }

    @Override
    public void deleteById(Long id) {
        tvShowJpaRepository.deleteById(id);
    }

    @Override
    @Transactional
    public void updateTrackingType(Long id, TrackingType trackingType) {
        tvShowJpaRepository.findById(id).ifPresent(tvShow -> {
            tvShow.setTrackingType(trackingType);
            tvShow.setUpdatedAt(OffsetDateTime.now());
        });
    }

    @Override
    public Optional<Season> findSeasonById(Long seasonId) {
        return seasonJpaRepository.findById(seasonId).map(tvShowMapper::mapSeasonEntityToSeason);
    }

    @Override
    @Transactional
    public void updateSeasonRating(Long seasonId, Double rating) {
        seasonJpaRepository.findById(seasonId).ifPresent(season -> {
            season.setRating(rating);
            season.getTvShow().setUpdatedAt(OffsetDateTime.now());
        });
    }

    @Override
    @Transactional
    public void markAllEpisodesWatched(Long id) {
        tvShowJpaRepository.findById(id).ifPresent(tvShow ->
                tvShow.getSeasons().forEach(season -> season.setWatchedCount(season.getEpisodeCount())));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<TrackingType, Long> countByTrackingType(String provider) {
        return tvShowJpaRepository.countByTrackingType(provider).stream()
                .collect(Collectors.toMap(TrackingTypeCount::trackingType, TrackingTypeCount::count));
    }

    @Override
    public Map<String, Long> countTVShowsPerProvider(TrackingType trackingType) {
        return tvShowJpaRepository.countTVShowsPerProvider(trackingType).stream()
                .collect(Collectors.toMap(row -> (String) row[0], row -> (Long) row[1]));
    }

    @Override
    @Transactional
    public void updateSeasonWatchedCount(Long seasonId, int watchedCount) {
        seasonJpaRepository.findById(seasonId).ifPresent(season -> {
            season.setWatchedCount(watchedCount);
            season.getTvShow().setUpdatedAt(OffsetDateTime.now());
        });
    }

    @Override
    @Transactional
    public void updateSyncedData(TVShow tvShow) {
        tvShowJpaRepository.findById(tvShow.getId()).ifPresent(tvShowEntity -> {
            tvShowMapper.updateEntityFromDomain(tvShow, tvShowEntity);
            if (!tvShowEntity.getVodProviders().equals(tvShow.getVodProviders())) {
                tvShowEntity.setVodProviders(tvShow.getVodProviders());
            }

            Map<Integer, SeasonEntity> existingSeasons = tvShowEntity.getSeasons().stream()
                    .collect(Collectors.toMap(SeasonEntity::getSeasonNumber, Function.identity()));
            for (Season season : tvShow.getSeasons()) {
                SeasonEntity existingSeason = existingSeasons.get(season.getSeasonNumber());
                if (existingSeason == null) {
                    tvShowEntity.addSeason(tvShowMapper.mapSeasonToSeasonEntity(season));
                } else {
                    existingSeason.setName(season.getName());
                    existingSeason.setAirDate(season.getAirDate());
                    existingSeason.setEpisodeCount(season.getEpisodeCount());
                }
            }
        });
    }
}
