package com.matkon.gamelog.api.movie;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovieSearchResponse {

    private Long tmdbId;
    private @Nullable String poster;
    private String title;
    private @Nullable String originalTitle;
    private @Nullable LocalDate releaseDate;
    private @Nullable Long libraryId;
}