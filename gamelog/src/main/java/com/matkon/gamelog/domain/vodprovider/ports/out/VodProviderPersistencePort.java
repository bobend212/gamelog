package com.matkon.gamelog.domain.vodprovider.ports.out;

import com.matkon.gamelog.domain.vodprovider.model.VodProviderSubscription;

import java.util.List;

public interface VodProviderPersistencePort {

    List<VodProviderSubscription> findAll();

    boolean updateSubscription(Long id, boolean subscribed);
}
