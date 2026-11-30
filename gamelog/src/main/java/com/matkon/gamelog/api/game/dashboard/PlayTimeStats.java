package com.matkon.gamelog.api.game.dashboard;

public record PlayTimeStats(
        long totalHours,
        long completedHours,
        long droppedHours
) {
}
