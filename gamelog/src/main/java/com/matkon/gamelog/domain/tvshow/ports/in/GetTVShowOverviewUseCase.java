package com.matkon.gamelog.domain.tvshow.ports.in;

import com.matkon.gamelog.domain.common.model.ContentLanguage;

public interface GetTVShowOverviewUseCase {

    String getOverview(Long tvShowId, ContentLanguage language);
}
