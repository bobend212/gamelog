package com.matkon.gamelog.infrastructure.game.database;

import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.game.model.dashboard.RecentGameDto;
import com.matkon.gamelog.domain.game.model.dashboard.YearCompletionStatDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface GameJpaRepository extends JpaRepository<GameEntity, Long> {

    Optional<GameEntity> findByIgdbId(Long igdbId);

    boolean existsByIgdbId(Long igdbId);

    Optional<GameEntity> findById(Long id);

    List<GameEntity> findByStatusIn(Collection<GameStatus> statuses);

    List<GameEntity> findByIgdbIdIn(List<Long> igdbIds);

    @Transactional
    @Modifying
    @Query("""
            UPDATE GameEntity g
            SET g.title = :title, g.releaseDate = :releaseDate, g.imageUrl = :imageUrl
            WHERE g.id = :id
            """)
    int updateSyncedFields(@Param("id") Long id,
                           @Param("title") String title,
                           @Param("releaseDate") LocalDate releaseDate,
                           @Param("imageUrl") String imageUrl);

    @Query("""
            SELECT g
            FROM GameEntity g
            WHERE (:status IS NULL OR g.status = :status)
              AND (:searchTerm IS NULL OR :searchTerm = '' OR LOWER(g.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')))
            ORDER BY
                     CASE WHEN :sortBy = 'RELEASE_DATE' AND g.releaseDate IS NULL THEN 1 ELSE 0 END ASC,
                     CASE WHEN :sortBy = 'COMPLETED_AT' AND g.completedAt IS NULL THEN 1 ELSE 0 END ASC,
                     CASE WHEN :sortBy = 'RATING' AND g.rating IS NULL THEN 1 ELSE 0 END ASC,
                     CASE WHEN :sortBy = 'UPDATED_AT' AND g.updatedAt IS NULL THEN 1 ELSE 0 END ASC,
                     CASE WHEN :sortBy = 'CREATED_AT' AND g.createdAt IS NULL THEN 1 ELSE 0 END ASC,
                     CASE WHEN :sortBy = 'TITLE' AND :sortDirection = 'ASC' THEN LOWER(g.title) END ASC,
                     CASE WHEN :sortBy = 'TITLE' AND :sortDirection = 'DESC' THEN LOWER(g.title) END DESC,
                     CASE WHEN :sortBy = 'RELEASE_DATE' AND :sortDirection = 'ASC' THEN g.releaseDate END ASC NULLS LAST,
                     CASE WHEN :sortBy = 'RELEASE_DATE' AND :sortDirection = 'DESC' THEN g.releaseDate END DESC NULLS LAST,
                     CASE WHEN :sortBy = 'COMPLETED_AT' AND :sortDirection = 'ASC' THEN g.completedAt END ASC NULLS LAST,
                     CASE WHEN :sortBy = 'COMPLETED_AT' AND :sortDirection = 'DESC' THEN g.completedAt END DESC NULLS LAST,
                     CASE WHEN :sortBy = 'RATING' AND :sortDirection = 'ASC' THEN g.rating END ASC NULLS LAST,
                     CASE WHEN :sortBy = 'RATING' AND :sortDirection = 'DESC' THEN g.rating END DESC NULLS LAST,
                     CASE WHEN :sortBy = 'UPDATED_AT' AND :sortDirection = 'ASC' THEN g.updatedAt END ASC,
                     CASE WHEN :sortBy = 'UPDATED_AT' AND :sortDirection = 'DESC' THEN g.updatedAt END DESC,
                     CASE WHEN :sortBy = 'CREATED_AT' AND :sortDirection = 'ASC' THEN g.createdAt END ASC,
                     CASE WHEN :sortBy = 'CREATED_AT' AND :sortDirection = 'DESC' THEN g.createdAt END DESC,
                     CASE WHEN :sortBy = 'DEFAULT' AND :status IS NULL AND g.status = 'PLAYING' THEN 0
                          WHEN :sortBy = 'DEFAULT' AND :status IS NULL AND g.status = 'COMPLETED' THEN 1
                          WHEN :sortBy = 'DEFAULT' THEN 2 ELSE 0 END ASC,
                     CASE WHEN :sortBy = 'DEFAULT' AND :status = 'COMPLETED' AND g.completedAt IS NULL THEN 1
                          WHEN :sortBy = 'DEFAULT' AND :status IS NULL AND g.status = 'COMPLETED' AND g.completedAt IS NULL THEN 1
                          ELSE 0 END ASC,
                     CASE WHEN :sortBy = 'DEFAULT' AND :status = 'COMPLETED' THEN g.completedAt
                          WHEN :sortBy = 'DEFAULT' AND :status IS NOT NULL THEN g.updatedAt
                          WHEN :sortBy = 'DEFAULT' AND g.status = 'COMPLETED' THEN g.completedAt
                          WHEN :sortBy = 'DEFAULT' THEN g.updatedAt END DESC
            """)
    Page<GameEntity> findGamesByStatus(
            @Param("status") GameStatus status,
            @Param("searchTerm") String searchTerm,
            @Param("sortBy") String sortBy,
            @Param("sortDirection") String sortDirection,
            Pageable pageable
    );

    @Query("""
            SELECT new com.matkon.gamelog.infrastructure.game.database.GameStatusCount(g.status, COUNT(g), COALESCE(SUM(g.playTime), 0))
            FROM GameEntity g
            GROUP BY g.status
            """)
    List<GameStatusCount> countGamesByStatus();

    @Query("""
            SELECT new com.matkon.gamelog.domain.game.model.dashboard.YearCompletionStatDto(
                YEAR(g.completedAt),
                COUNT(g),
                COALESCE(SUM(g.playTime), 0)
            )
            FROM GameEntity g
            WHERE g.completedAt IS NOT NULL
            GROUP BY YEAR(g.completedAt)
            ORDER BY YEAR(g.completedAt)
            """)
    List<YearCompletionStatDto> completionsPerYear();

    @Query("""
            SELECT new com.matkon.gamelog.domain.game.model.dashboard.RecentGameDto(
                g.id,
                g.title,
                g.updatedAt,
                g.status,
                g.releaseDate,
                g.imageUrl,
                g.playTime
            )
            FROM GameEntity g
            ORDER BY g.updatedAt DESC
            """)
    List<RecentGameDto> recentlyUpdated(Pageable pageable);
}
