package com.matkon.gamelog.domain.tvshow.ports.in;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.tvshow.model.TVShowDetails;

public interface GetTVShowDetailsUseCase {

    TVShowDetails getDetails(Long tvShowId, ContentLanguage language);
}
