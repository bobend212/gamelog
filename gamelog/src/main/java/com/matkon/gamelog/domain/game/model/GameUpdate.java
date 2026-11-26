package com.matkon.gamelog.domain.game.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.Optional;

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
}
