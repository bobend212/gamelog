package com.matkon.gamelog.api.admin;

import com.matkon.gamelog.domain.user.model.Role;
import jakarta.validation.constraints.NotNull;

public record UserAccessRequest(@NotNull Role role, boolean enabled) {
}
