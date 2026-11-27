package com.matkon.gamelog.domain.vodprovider.ports.in;

import com.matkon.gamelog.domain.vodprovider.model.VodProviderSubscription;

import java.util.List;

public interface GetVodProvidersUseCase {

    List<VodProviderSubscription> getVodProviders();
}
