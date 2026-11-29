package com.matkon.gamelog.api.movie;

import com.matkon.gamelog.api.common.VodProviderResponse;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MovieListResponse {

    private Long id;
    private String title;
    private @Nullable String originalTitle;
    private @Nullable LocalDate releaseDate;
    private @Nullable LocalDate availableDate;
    private @Nullable String status;
    private @Nullable String poster;
    private Set<String> genres;
    private Set<VodProviderResponse> vodProviders;
}