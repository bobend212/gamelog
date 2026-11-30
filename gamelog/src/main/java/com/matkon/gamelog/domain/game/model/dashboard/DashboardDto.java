package com.matkon.gamelog.domain.game.model.dashboard;


import java.util.List;

public record DashboardDto(
        GameStatsDto stats,
        PlayTimeStatsDto playTime,
        List<YearCompletionStatDto> yearlyCompletions,
        List<RecentGameDto> recentlyUpdated
) {
}
