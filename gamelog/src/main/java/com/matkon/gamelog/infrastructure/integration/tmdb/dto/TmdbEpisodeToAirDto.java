package com.matkon.gamelog.infrastructure.integration.tmdb.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class TmdbEpisodeToAirDto {

    private int season_number;
    private int episode_number;
    private String air_date;
}
