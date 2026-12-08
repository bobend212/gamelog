package com.matkon.gamelog.api.auth;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChangePasswordRequest(@NotNull String currentPassword, @NotNull @Size(min = 8, max = 72) String newPassword) {
}
