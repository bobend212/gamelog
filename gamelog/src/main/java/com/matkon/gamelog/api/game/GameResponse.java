package com.matkon.gamelog.api.game;

import com.matkon.gamelog.domain.game.model.GameStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
class GameResponse {
    private Long id;
    private GameStatus status;
    private @Nullable Double rating;
    private @Nullable String notes;
    private @Nullable String platform;
    private boolean favorite;
    private OffsetDateTime createdAt;
    private OffsetDateTime updatedAt;
    private @Nullable LocalDate completedAt;
    private Long igdbId;
    private String title;
    private @Nullable LocalDate releaseDate;
    private @Nullable String imageUrl;
    private @Nullable Integer playTime;
}
