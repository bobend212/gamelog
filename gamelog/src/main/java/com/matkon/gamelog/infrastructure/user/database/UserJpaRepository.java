package com.matkon.gamelog.infrastructure.user.database;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserJpaRepository extends JpaRepository<UserEntity, Long> {

    Optional<UserEntity> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    @Transactional
    @Modifying
    @Query("UPDATE UserEntity u SET u.lastLoginAt = :at WHERE lower(u.username) = lower(:username)")
    void updateLastLoginAt(@Param("username") String username, @Param("at") OffsetDateTime at);

    @Query(value = """
            SELECT u.id,
                   (SELECT count(*) FROM games g WHERE g.user_id = u.id),
                   (SELECT count(*) FROM movies m WHERE m.user_id = u.id),
                   (SELECT count(*) FROM tv_shows t WHERE t.user_id = u.id)
            FROM users u
            """, nativeQuery = true)
    List<Object[]> countLibraryItemsPerUser();
}
