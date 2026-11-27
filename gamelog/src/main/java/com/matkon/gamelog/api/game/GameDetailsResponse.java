package com.matkon.gamelog.api.game;

import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;

public record GameDetailsResponse(GameResponse game, @Nullable ExternalDetails details) {

    public record ExternalDetails(
            @Nullable String storyline,
            @Nullable String summary,
            @Nullable LocalDate igdbLastUpdated,
            @Nullable String additionalImageUrl,
            @Nullable String igdbUrl,
            List<PlatformReleaseDates> releaseDates
    ) {
    }

    public record PlatformReleaseDates(String platform, List<ReleaseInfo> releases) {
    }

    public record ReleaseInfo(LocalDate date, @Nullable String status) {
    }
}
