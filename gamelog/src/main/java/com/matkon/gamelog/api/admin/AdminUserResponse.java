package com.matkon.gamelog.api.admin;

import com.matkon.gamelog.domain.user.model.Role;
import org.jspecify.annotations.Nullable;

import java.time.OffsetDateTime;

public record AdminUserResponse(long id, String username, Role role, boolean enabled, OffsetDateTime createdAt,
                                @Nullable OffsetDateTime lastLoginAt, long games, long movies, long tvShows) {
}
