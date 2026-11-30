package com.matkon.gamelog.api.admin;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserPasswordRequest(@NotNull @Size(min = 8, max = 72) String password) {
}
