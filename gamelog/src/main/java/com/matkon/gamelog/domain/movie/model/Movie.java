package com.matkon.gamelog.domain.movie.model;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.VodProvider;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

@Builder
@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
public class Movie {

    private Long id;
    private Long tmdbId;
    private String title;
    private String originalTitle;
    private LocalDate releaseDate;
    private LocalDate releaseDatePl;
    private LocalDate digitalReleaseDate;
    private LocalDate digitalReleaseDatePl;
    private String status;
    private String poster;
    private Set<Genre> genres;
    private Set<VodProvider> vodProviders;
    private OffsetDateTime createdAt;
    private String overview;
    private int runtime;
    private String trailerKey;
    private List<String> backdrops;

    public LocalDate availableDate(ContentLanguage language) {
        return language == ContentLanguage.PL
                ? firstNonNull(digitalReleaseDatePl, digitalReleaseDate, releaseDatePl, releaseDate)
                : firstNonNull(digitalReleaseDate, releaseDate);
    }

    private static LocalDate firstNonNull(LocalDate... dates) {
        return Stream.of(dates).filter(Objects::nonNull).findFirst().orElse(null);
    }
}
