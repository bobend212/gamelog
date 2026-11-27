package com.matkon.gamelog.api.tvshow;

public record TVShowStatsResponse(
        long total,
        long watching,
        long upToDate,
        long completed,
        long onHold,
        long dropped,
        long wishlist
) {
}
