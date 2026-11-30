package com.matkon.gamelog.domain.game.model.dashboard;

public record PlayTimeStatsDto(
        long totalHours,
        long completedHours,
        long droppedHours
) {
}
