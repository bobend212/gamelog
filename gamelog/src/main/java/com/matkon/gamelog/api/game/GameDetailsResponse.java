package com.matkon.gamelog.api.game;

import java.time.LocalDate;
import java.util.List;

public record GameDetailsResponse(GameResponse game, ExternalDetails details) {

    public record ExternalDetails(
            String storyline,
            String summary,
            LocalDate igdbLastUpdated,
            String additionalImageUrl,
            String igdbUrl,
            List<PlatformReleaseDates> releaseDates
    ) {
    }

    public record PlatformReleaseDates(String platform, List<ReleaseInfo> releases) {
    }

    public record ReleaseInfo(LocalDate date, String status) {
    }
}
