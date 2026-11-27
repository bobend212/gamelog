package com.matkon.gamelog.domain.tvshow.ports.in;

import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;

import java.util.List;

public interface GetTVShowProvidersUseCase {
    List<VodProvider> getProviders(TrackingType trackingType);
}
