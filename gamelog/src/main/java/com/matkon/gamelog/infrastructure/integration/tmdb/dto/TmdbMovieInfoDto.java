package com.matkon.gamelog.infrastructure.integration.tmdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
public class TmdbMovieInfoDto {

    private String overview;
    private int runtime;
    @JsonProperty("release_dates")
    private JsonNode releaseDates;
}
