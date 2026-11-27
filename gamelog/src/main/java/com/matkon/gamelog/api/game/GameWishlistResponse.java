package com.matkon.gamelog.api.game;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
class GameWishlistResponse {
    private Long id;
    private String title;
    private @Nullable LocalDate releaseDate;
    private boolean tba;
    private @Nullable Long daysToRelease;
    private boolean released;
    private @Nullable String imageUrl;
}
