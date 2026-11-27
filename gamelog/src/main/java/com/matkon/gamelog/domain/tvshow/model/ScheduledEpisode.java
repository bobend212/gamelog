package com.matkon.gamelog.domain.tvshow.model;

import java.time.LocalDate;

public record ScheduledEpisode(int seasonNumber, int episodeNumber, LocalDate airDate) {
}
