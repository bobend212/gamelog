package com.matkon.gamelog.infrastructure.movie.database;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface MovieJpaRepository extends JpaRepository<MovieEntity, Long> {

    @Query("SELECT m FROM MovieEntity m " +
            "LEFT JOIN FETCH m.genres " +
            "LEFT JOIN FETCH m.vodProviders " +
            "WHERE m.id = :id")
    Optional<MovieEntity> findById(@Param("id") Long id);

    Optional<MovieEntity> findByTmdbId(Long tmdbId);

    boolean existsByTmdbId(Long tmdbId);

    @EntityGraph(attributePaths = {"genres", "vodProviders"})
    @Query(
            value = """
                    SELECT m
                    FROM MovieEntity m
                    WHERE (
                          LOWER(m.title) LIKE LOWER(CONCAT('%', :search, '%'))
                       OR LOWER(m.originalTitle) LIKE LOWER(CONCAT('%', :search, '%'))
                       OR EXISTS (SELECT 1 FROM MovieEntity mg JOIN mg.genres g
                                  WHERE mg.id = m.id AND LOWER(g.name) LIKE LOWER(CONCAT('%', :search, '%')))
                       OR EXISTS (SELECT 1 FROM MovieEntity mv JOIN mv.vodProviders vp
                                  WHERE mv.id = m.id AND LOWER(vp.name) LIKE LOWER(CONCAT('%', :search, '%'))))
                      AND (:provider IS NULL OR EXISTS (SELECT 1 FROM MovieEntity mp JOIN mp.vodProviders p
                                  WHERE mp.id = m.id AND p.id = :provider))
                      AND (:subscribed = false OR EXISTS (SELECT 1 FROM MovieEntity ms JOIN ms.vodProviders ps
                                  WHERE ms.id = m.id AND ps.subscribed = true))
                      AND (:genre IS NULL OR EXISTS (SELECT 1 FROM MovieEntity mf JOIN mf.genres gf
                                  WHERE mf.id = m.id AND gf.id = :genre))
                      AND (:availability = 'ALL'
                       OR (:availability = 'RELEASED' AND m.releaseDate <= :today)
                       OR (:availability = 'UPCOMING' AND (m.releaseDate IS NULL OR m.releaseDate > :today)))
                    ORDER BY
                        CASE WHEN :availability = 'UPCOMING' THEN m.releaseDate END ASC NULLS LAST,
                        m.releaseDate DESC NULLS LAST,
                        m.createdAt DESC
                    """,
            countQuery = """
                    SELECT COUNT(m)
                    FROM MovieEntity m
                    WHERE (
                          LOWER(m.title) LIKE LOWER(CONCAT('%', :search, '%'))
                       OR LOWER(m.originalTitle) LIKE LOWER(CONCAT('%', :search, '%'))
                       OR EXISTS (SELECT 1 FROM MovieEntity mg JOIN mg.genres g
                                  WHERE mg.id = m.id AND LOWER(g.name) LIKE LOWER(CONCAT('%', :search, '%')))
                       OR EXISTS (SELECT 1 FROM MovieEntity mv JOIN mv.vodProviders vp
                                  WHERE mv.id = m.id AND LOWER(vp.name) LIKE LOWER(CONCAT('%', :search, '%'))))
                      AND (:provider IS NULL OR EXISTS (SELECT 1 FROM MovieEntity mp JOIN mp.vodProviders p
                                  WHERE mp.id = m.id AND p.id = :provider))
                      AND (:subscribed = false OR EXISTS (SELECT 1 FROM MovieEntity ms JOIN ms.vodProviders ps
                                  WHERE ms.id = m.id AND ps.subscribed = true))
                      AND (:genre IS NULL OR EXISTS (SELECT 1 FROM MovieEntity mf JOIN mf.genres gf
                                  WHERE mf.id = m.id AND gf.id = :genre))
                      AND (:availability = 'ALL'
                       OR (:availability = 'RELEASED' AND m.releaseDate <= :today)
                       OR (:availability = 'UPCOMING' AND (m.releaseDate IS NULL OR m.releaseDate > :today)))
                    """
    )
    Page<MovieEntity> findMovies(Pageable pageable,
                                 @Param("search") String search,
                                 @Param("provider") Long provider,
                                 @Param("subscribed") boolean subscribed,
                                 @Param("genre") Long genre,
                                 @Param("availability") String availability,
                                 @Param("today") LocalDate today);

    List<MovieEntity> findByTmdbIdIn(Collection<Long> tmdbIds);

    @Query("""
            SELECT p.id, p.name, p.logoPath, COUNT(m)
            FROM MovieEntity m JOIN m.vodProviders p
            WHERE :genre IS NULL OR EXISTS (SELECT 1 FROM MovieEntity mf JOIN mf.genres gf
                                            WHERE mf.id = m.id AND gf.id = :genre)
            GROUP BY p.id, p.name, p.logoPath
            ORDER BY COUNT(m) DESC, p.name
            """)
    List<Object[]> countMoviesPerProvider(@Param("genre") Long genre);

    @Query("""
            SELECT g.id, g.name, COUNT(m)
            FROM MovieEntity m JOIN m.genres g
            WHERE (:provider IS NULL OR EXISTS (SELECT 1 FROM MovieEntity mp JOIN mp.vodProviders p
                                                WHERE mp.id = m.id AND p.id = :provider))
              AND (:subscribed = false OR EXISTS (SELECT 1 FROM MovieEntity ms JOIN ms.vodProviders ps
                                                  WHERE ms.id = m.id AND ps.subscribed = true))
            GROUP BY g.id, g.name
            ORDER BY COUNT(m) DESC, g.name
            """)
    List<Object[]> countMoviesPerGenre(@Param("provider") Long provider, @Param("subscribed") boolean subscribed);
}
