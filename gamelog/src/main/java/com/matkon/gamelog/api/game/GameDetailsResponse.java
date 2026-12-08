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
            List<PlatformReleaseDates> releaseDates,
            List<String> genres,
            List<String> themes,
            List<String> gameModes,
            List<String> perspectives,
            List<String> developers,
            List<String> publishers,
            @Nullable String trailerKey,
            List<GameVideo> videos,
            List<String> screenshots,
            @Nullable TimeToBeat timeToBeat
    ) {
    }

    public record PlatformReleaseDates(String platform, List<ReleaseInfo> releases) {
    }

    public record ReleaseInfo(LocalDate date, @Nullable String status) {
    }

    public record GameVideo(String key, @Nullable String name) {
    }

    public record TimeToBeat(
            @Nullable Integer mainStory,
            @Nullable Integer mainExtras,
            @Nullable Integer completionist,
            int submissions
    ) {
    }
}
