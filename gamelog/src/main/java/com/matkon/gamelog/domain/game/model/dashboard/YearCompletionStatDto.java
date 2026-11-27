package com.matkon.gamelog.domain.game.model.dashboard;

public record YearCompletionStatDto(
        int year,
        long count,
        long hours
) {}
