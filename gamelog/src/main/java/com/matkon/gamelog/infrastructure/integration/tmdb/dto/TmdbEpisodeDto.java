package com.matkon.gamelog.infrastructure.integration.tmdb.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TmdbEpisodeDto {

    private int episode_number;
    private String name;
    private String overview;
    private String air_date;
    private Integer runtime;
    private String still_path;
    private double vote_average;
    private String episode_type;
}
