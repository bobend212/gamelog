package com.matkon.gamelog.infrastructure.integration.tmdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
public class TmdbTVShowSaveDto {

    private Long id;
    private String name;
    private String original_name;
    private String original_language;
    private String poster_path;
    private List<TmdbSeasonSaveDto> seasons;
    private String status;
    private LocalDate first_air_date;
    private int number_of_episodes;
    private int number_of_seasons;
    private LocalDate last_air_date;
    private TmdbEpisodeToAirDto last_episode_to_air;
    private TmdbEpisodeToAirDto next_episode_to_air;
    @JsonProperty("watch/providers")
    private JsonNode watchProviders;
    private JsonNode translations;
    private JsonNode videos;
    private JsonNode images;
}
