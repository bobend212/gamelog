package com.matkon.gamelog.infrastructure.tvshow.database;

import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TVShowJpaRepository extends JpaRepository<TVShowEntity, Long> {

    @Query("SELECT t FROM TVShowEntity t " +
            "LEFT JOIN FETCH t.seasons " +
            "LEFT JOIN FETCH t.vodProviders " +
            "WHERE t.id = :id")
    Optional<TVShowEntity> findById(@Param("id") Long id);

    @Query("SELECT new com.matkon.gamelog.infrastructure.tvshow.database.TrackingTypeCount(t.trackingType, COUNT(t)) " +
            "FROM TVShowEntity t " +
            "WHERE (:provider = '' OR EXISTS (SELECT 1 FROM TVShowEntity tp JOIN tp.vodProviders p " +
            "WHERE tp.id = t.id AND (p = :provider OR p LIKE CONCAT('%;', :provider)))) " +
            "GROUP BY t.trackingType")
    List<TrackingTypeCount> countByTrackingType(@Param("provider") String provider);

    Optional<TVShowEntity> findByTmdbId(Long tmdbId);

    boolean existsByTmdbId(Long tmdbId);

    @EntityGraph(attributePaths = {"seasons", "vodProviders"})
    List<TVShowEntity> findByTrackingType(TrackingType trackingType);

    @EntityGraph(attributePaths = {"seasons", "vodProviders"})
    List<TVShowEntity> findAllWithSeasonsBy();

    @EntityGraph(attributePaths = {"seasons", "vodProviders"})
    List<TVShowEntity> findByTmdbIdIn(List<Long> tmdbIds);

    @Query(value = "SELECT DISTINCT t FROM TVShowEntity t " +
            "LEFT JOIN t.vodProviders vp " +
            "WHERE (:search IS NULL OR " +
            "LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
            "LOWER(vp) LIKE LOWER(CONCAT('%', :search, '%'))) " +
            "AND (:provider = '' OR EXISTS (SELECT 1 FROM TVShowEntity tp JOIN tp.vodProviders p " +
            "WHERE tp.id = t.id AND (p = :provider OR p LIKE CONCAT('%;', :provider)))) " +
            "AND (:trackingType IS NULL OR t.trackingType = :trackingType)",

            countQuery = "SELECT COUNT(DISTINCT t) FROM TVShowEntity t " +
                    "LEFT JOIN t.vodProviders vp " +
                    "WHERE (:search IS NULL OR " +
                    "LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%')) OR " +
                    "LOWER(vp) LIKE LOWER(CONCAT('%', :search, '%'))) " +
                    "AND (:provider = '' OR EXISTS (SELECT 1 FROM TVShowEntity tp JOIN tp.vodProviders p " +
                    "WHERE tp.id = t.id AND (p = :provider OR p LIKE CONCAT('%;', :provider)))) " +
                    "AND (:trackingType IS NULL OR t.trackingType = :trackingType)")
    Page<TVShowEntity> findTVShows(
            @Param("search") String search,
            @Param("provider") String provider,
            @Param("trackingType") TrackingType trackingType,
            Pageable pageable);

    @Query("SELECT vp, COUNT(t) FROM TVShowEntity t JOIN t.vodProviders vp " +
            "WHERE (:trackingType IS NULL OR t.trackingType = :trackingType) GROUP BY vp")
    List<Object[]> countTVShowsPerProvider(@Param("trackingType") TrackingType trackingType);
}