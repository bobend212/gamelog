package com.matkon.gamelog.domain.tvshow.ports.in;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TVShowSort;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;

public interface GetTVShowsUseCase {

    PageResult<TVShow> getAllTVShows(int page, int size, String search, Long provider, boolean subscribed,
                                      TrackingType trackingType, TVShowSort sortBy, SortDirection sortDirection,
                                      ContentLanguage language);
}
