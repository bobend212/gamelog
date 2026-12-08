package com.matkon.gamelog.api.admin;

import com.matkon.gamelog.domain.user.model.Role;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9._-]{3,50}",
                message = "must be 3 to 50 letters, digits, dots, dashes or underscores") String username,
        @NotNull @Size(min = 8, max = 72) String password,
        @NotNull Role role) {
}
