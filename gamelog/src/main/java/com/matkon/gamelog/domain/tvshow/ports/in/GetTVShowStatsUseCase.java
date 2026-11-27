package com.matkon.gamelog.domain.tvshow.ports.in;

import com.matkon.gamelog.domain.tvshow.model.TVShowStats;

public interface GetTVShowStatsUseCase {

    TVShowStats getStats(Long provider, boolean subscribed);
}
