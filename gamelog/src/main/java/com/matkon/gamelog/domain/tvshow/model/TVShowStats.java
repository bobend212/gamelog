package com.matkon.gamelog.domain.tvshow.model;

public record TVShowStats(
        long total,
        long watching,
        long upToDate,
        long completed,
        long onHold,
        long dropped,
        long wishlist
) {
}
