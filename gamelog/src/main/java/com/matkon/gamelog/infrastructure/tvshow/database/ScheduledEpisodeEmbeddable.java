package com.matkon.gamelog.infrastructure.tvshow.database;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Embeddable
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class ScheduledEpisodeEmbeddable {

    private Integer seasonNumber;
    private Integer episodeNumber;
    private LocalDate airDate;
}
