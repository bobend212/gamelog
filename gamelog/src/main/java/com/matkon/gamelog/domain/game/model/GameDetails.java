package com.matkon.gamelog.domain.game.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

@Builder
@AllArgsConstructor
@Getter
@Setter
@NoArgsConstructor
public class GameDetails {

    private String storyline;
    private String summary;
    private LocalDate igdbLastUpdated;
    private String additionalImageUrl;
    private String igdbUrl;
    private List<PlatformReleaseDates> releaseDates;
    private List<String> genres;
    private List<String> themes;
    private List<String> gameModes;
    private List<String> perspectives;
    private List<String> developers;
    private List<String> publishers;
    private String trailerKey;
    private List<GameVideo> videos;
    private List<String> screenshots;
    private TimeToBeat timeToBeat;
}
