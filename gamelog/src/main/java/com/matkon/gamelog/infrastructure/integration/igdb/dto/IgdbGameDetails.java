package com.matkon.gamelog.infrastructure.integration.igdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class IgdbGameDetails {

    private String storyline;
    private String summary;

    @JsonProperty("updated_at")
    private Long updatedAt;

    private String url;

    private List<IgdbScreenshot> screenshots;

    private List<IgdbArtwork> artworks;

    private List<IgdbVideo> videos;

    private List<IgdbName> genres;

    private List<IgdbName> themes;

    @JsonProperty("game_modes")
    private List<IgdbName> gameModes;

    @JsonProperty("player_perspectives")
    private List<IgdbName> playerPerspectives;

    @JsonProperty("involved_companies")
    private List<IgdbInvolvedCompany> involvedCompanies;

    @JsonProperty("release_dates")
    private List<IgdbReleaseDate> releaseDates;
}