package com.matkon.gamelog.api.game;

import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

record GameSearchResponse(
        Long externalId,
        String title,
        @Nullable String imageUrl,
        @Nullable LocalDate releaseDate
) {}
