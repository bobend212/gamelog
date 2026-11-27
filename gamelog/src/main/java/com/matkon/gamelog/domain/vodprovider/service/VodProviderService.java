package com.matkon.gamelog.domain.vodprovider.service;

import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.domain.vodprovider.model.VodProviderSubscription;
import com.matkon.gamelog.domain.vodprovider.ports.in.GetVodProvidersUseCase;
import com.matkon.gamelog.domain.vodprovider.ports.in.UpdateVodProviderSubscriptionUseCase;
import com.matkon.gamelog.domain.vodprovider.ports.out.VodProviderPersistencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class VodProviderService implements GetVodProvidersUseCase, UpdateVodProviderSubscriptionUseCase {

    private final VodProviderPersistencePort vodProviderPersistencePort;

    @Override
    public List<VodProviderSubscription> getVodProviders() {
        return vodProviderPersistencePort.findAll();
    }

    @Override
    public void updateSubscription(Long id, boolean subscribed) {
        if (!vodProviderPersistencePort.updateSubscription(id, subscribed)) {
            throw new ItemNotFoundException("Streaming service with ID '%s' not found in the database".formatted(id));
        }
    }
}
