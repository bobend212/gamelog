package com.matkon.gamelog.domain.tvshow.ports.out;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.tvshow.model.Episode;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TVShowDetails;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface TVShowInfoPort {

    List<TVShow> searchTVShows(String query);

    TVShow getSaveTVShowDetails(Long tmdbId);

    Map<Long, TVShow> getTVShowsDetails(Collection<Long> tmdbIds);

    List<Episode> getSeasonEpisodes(Long tmdbId, int seasonNumber, ContentLanguage language);

    TVShowDetails getTVShowDetails(Long tmdbId, ContentLanguage language);
}
