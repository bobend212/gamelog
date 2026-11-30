package com.matkon.gamelog.infrastructure.integration.tmdb.dto;

import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

@Getter
@Setter
public class TmdbMovieInfoDto {

    private int runtime;
    private JsonNode translations;
    private JsonNode videos;
    private JsonNode images;
}
