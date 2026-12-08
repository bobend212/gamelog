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
            "WHERE (:provider IS NULL OR EXISTS (SELECT 1 FROM TVShowEntity tp JOIN tp.vodProviders p " +
            "WHERE tp.id = t.id AND p.id = :provider)) " +
            "AND (:subscribed = false OR EXISTS (SELECT 1 FROM TVShowEntity ts JOIN ts.vodProviders ps " +
            "WHERE ts.id = t.id AND ps.id IN (SELECT s.providerId FROM VodProviderSubscriptionEntity s))) " +
            "GROUP BY t.trackingType")
    List<TrackingTypeCount> countByTrackingType(@Param("provider") Long provider, @Param("subscribed") boolean subscribed);

    Optional<TVShowEntity> findByTmdbId(Long tmdbId);

    boolean existsByTmdbId(Long tmdbId);

    @EntityGraph(attributePaths = {"seasons", "vodProviders"})
    List<TVShowEntity> findByTrackingType(TrackingType trackingType);

    @EntityGraph(attributePaths = {"seasons", "vodProviders"})
    List<TVShowEntity> findAllWithSeasonsBy();

    @EntityGraph(attributePaths = {"seasons", "vodProviders"})
    List<TVShowEntity> findByTmdbIdIn(List<Long> tmdbIds);

    String TV_SHOWS_FILTER = """
            WHERE (:search IS NULL
                   OR LOWER(t.name) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR LOWER(t.originalName) LIKE LOWER(CONCAT('%', :search, '%'))
                   OR EXISTS (SELECT 1 FROM TVShowEntity tv JOIN tv.vodProviders vp
                              WHERE tv.id = t.id AND LOWER(vp.name) LIKE LOWER(CONCAT('%', :search, '%'))))
              AND (:provider IS NULL OR EXISTS (SELECT 1 FROM TVShowEntity tp JOIN tp.vodProviders p
                              WHERE tp.id = t.id AND p.id = :provider))
              AND (:subscribed = false OR EXISTS (SELECT 1 FROM TVShowEntity ts JOIN ts.vodProviders ps
                              WHERE ts.id = t.id AND ps.id IN (SELECT s.providerId FROM VodProviderSubscriptionEntity s)))
              AND (:trackingType IS NULL OR t.trackingType = :trackingType)
            """;

    String TV_SHOW_TITLE = "LOWER(CASE WHEN :language = 'ORIGINAL' THEN COALESCE(t.originalName, t.name) ELSE t.name END)";

    @Query(value = "SELECT t FROM TVShowEntity t " + TV_SHOWS_FILTER +
            "ORDER BY CASE WHEN :sortBy = 'TITLE' AND :sortDirection = 'ASC' THEN " + TV_SHOW_TITLE + " END ASC, " +
            "CASE WHEN :sortBy = 'TITLE' AND :sortDirection = 'DESC' THEN " + TV_SHOW_TITLE + " END DESC, " +
            "CASE WHEN :sortBy = 'FIRST_AIR_DATE' AND :sortDirection = 'ASC' THEN t.firstAirDate END ASC NULLS LAST, " +
            "CASE WHEN :sortBy = 'FIRST_AIR_DATE' AND :sortDirection = 'DESC' THEN t.firstAirDate END DESC NULLS LAST, " +
            "CASE WHEN :sortBy = 'CREATED_AT' AND :sortDirection = 'ASC' THEN t.id END ASC, " +
            "CASE WHEN :sortBy = 'CREATED_AT' AND :sortDirection = 'DESC' THEN t.id END DESC, " +
            "CASE WHEN :sortBy = 'UPDATED_AT' AND :sortDirection = 'ASC' THEN t.updatedAt END ASC, " +
            "CASE WHEN :sortBy = 'UPDATED_AT' AND :sortDirection = 'DESC' THEN t.updatedAt END DESC, " +
            "t.id DESC",
            countQuery = "SELECT COUNT(t) FROM TVShowEntity t " + TV_SHOWS_FILTER)
    Page<TVShowEntity> findTVShows(
            @Param("search") String search,
            @Param("provider") Long provider,
            @Param("subscribed") boolean subscribed,
            @Param("trackingType") TrackingType trackingType,
            @Param("sortBy") String sortBy,
            @Param("sortDirection") String sortDirection,
            @Param("language") String language,
            Pageable pageable);

    @Query("SELECT p.id, p.name, p.logoPath, COUNT(t) FROM TVShowEntity t JOIN t.vodProviders p " +
            "WHERE (:trackingType IS NULL OR t.trackingType = :trackingType) " +
            "GROUP BY p.id, p.name, p.logoPath ORDER BY COUNT(t) DESC, p.name")
    List<Object[]> countTVShowsPerProvider(@Param("trackingType") TrackingType trackingType);
}