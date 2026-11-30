package com.matkon.gamelog.domain.tvshow.model;

import java.time.LocalDate;

public record Episode(int episodeNumber, String name, String overview, LocalDate airDate, Integer runtime,
                      String stillPath, double voteAverage, String episodeType) {
}
