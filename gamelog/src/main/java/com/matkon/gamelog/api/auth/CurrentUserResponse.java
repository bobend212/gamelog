package com.matkon.gamelog.api.auth;

import com.matkon.gamelog.domain.user.model.Role;

public record CurrentUserResponse(long id, String username, Role role) {
}
