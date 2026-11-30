package com.matkon.gamelog.infrastructure.integration.tmdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class TmdbMovieSaveDto {

    private Long id;
    private String title;
    private String original_title;
    private String original_language;
    private String poster_path;
    private String status;
    private LocalDate release_date;
    private List<TmdbMovieSaveGenreDto> genres;
    @JsonProperty("watch/providers")
    private JsonNode watchProviders;
    @JsonProperty("release_dates")
    private JsonNode releaseDates;
    private JsonNode translations;
}
