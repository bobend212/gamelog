package com.matkon.gamelog.api.game.dashboard;

public record YearCompletionStat(
        int year,
        long count,
        long hours
) {}
