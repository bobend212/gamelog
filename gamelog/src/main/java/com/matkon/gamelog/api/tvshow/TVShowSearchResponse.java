package com.matkon.gamelog.api.tvshow;

import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TVShowSearchResponse {

    private Long tmdbId;
    private String name;
    private String originalName;
    private @Nullable LocalDate firstAirDate;
    private @Nullable String posterPath;
    private @Nullable Long libraryId;
    private @Nullable TrackingType libraryTrackingType;
}