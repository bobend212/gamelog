package com.matkon.gamelog.domain.game.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Optional;
import java.util.function.Consumer;

@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
public class GameUpdate {

    private Optional<String> platform;
    private GameStatus status;
    private Optional<Double> rating;
    private Optional<String> notes;
    private Optional<LocalDate> completedAt;
    private Boolean favourite;
    private Optional<Integer> playTime;

    public void applyTo(Game game) {
        applyIfPresent(platform, game::setPlatform);
        Optional.ofNullable(status).ifPresent(game::setStatus);
        applyIfPresent(rating, game::setRating);
        applyIfPresent(notes, game::setNotes);
        applyIfPresent(completedAt, game::setCompletedAt);
        Optional.ofNullable(favourite).ifPresent(game::setFavourite);
        applyIfPresent(playTime, game::setPlayTime);
    }

    private static <T> void applyIfPresent(Optional<T> value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value.orElse(null));
        }
    }
}
