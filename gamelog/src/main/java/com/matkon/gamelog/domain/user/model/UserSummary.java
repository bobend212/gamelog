package com.matkon.gamelog.domain.user.model;

import java.time.OffsetDateTime;

public record UserSummary(Long id, String username, Role role, boolean enabled, OffsetDateTime createdAt,
                          OffsetDateTime lastLoginAt, long games, long movies, long tvShows) {
}
