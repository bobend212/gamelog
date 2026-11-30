package com.matkon.gamelog.api.game;

import com.matkon.gamelog.domain.game.model.GameStatus;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

record GameSearchResponse(
        Long externalId,
        String title,
        @Nullable String imageUrl,
        @Nullable LocalDate releaseDate,
        @Nullable Long libraryId,
        @Nullable GameStatus libraryStatus
) {}
