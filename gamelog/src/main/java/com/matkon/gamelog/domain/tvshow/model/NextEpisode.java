package com.matkon.gamelog.domain.tvshow.model;

import java.time.LocalDate;

public record NextEpisode(int seasonNumber, int episodeNumber, boolean aired, LocalDate airDate) {
}
