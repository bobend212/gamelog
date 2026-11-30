package com.matkon.gamelog.api.movie;

import com.matkon.gamelog.api.common.VodProviderResponse;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovieResponse {

    private Long id;
    private Long tmdbId;
    private String title;
    private @Nullable String originalTitle;
    private @Nullable String overview;
    private @Nullable LocalDate releaseDate;
    private @Nullable LocalDate releaseDatePl;
    private @Nullable LocalDate digitalReleaseDate;
    private @Nullable LocalDate digitalReleaseDatePl;
    private int runtime;
    private @Nullable String status;
    private @Nullable String poster;
    private Set<String> genres;
    private Set<VodProviderResponse> vodProviders;
    private OffsetDateTime createdAt;
    private @Nullable String trailerKey;
    private List<String> backdrops;
}