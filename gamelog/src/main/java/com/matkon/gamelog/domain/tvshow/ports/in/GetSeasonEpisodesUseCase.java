package com.matkon.gamelog.domain.tvshow.ports.in;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.tvshow.model.Episode;

import java.util.List;

public interface GetSeasonEpisodesUseCase {

    List<Episode> getSeasonEpisodes(Long tvShowId, int seasonNumber, ContentLanguage language);
}
