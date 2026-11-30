package com.matkon.gamelog.domain.vodprovider.ports.in;

public interface UpdateVodProviderSubscriptionUseCase {

    void updateSubscription(Long id, boolean subscribed);
}
