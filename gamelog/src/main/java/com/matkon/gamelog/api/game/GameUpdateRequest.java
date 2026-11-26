package com.matkon.gamelog.api.game;

import com.matkon.gamelog.domain.game.model.GameStatus;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Optional;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
class GameUpdateRequest {
    private Optional<String> platform;
    private GameStatus status;
    private Optional<@DecimalMin("0.0") @DecimalMax("10.0") Double> rating;
    private Optional<String> notes;
    private Optional<LocalDate> completedAt;
    private Boolean favourite;
    private Optional<@PositiveOrZero Integer> playTime;
}
