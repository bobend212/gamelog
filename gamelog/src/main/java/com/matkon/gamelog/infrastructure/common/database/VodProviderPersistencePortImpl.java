package com.matkon.gamelog.infrastructure.common.database;

import com.matkon.gamelog.domain.vodprovider.model.VodProviderSubscription;
import com.matkon.gamelog.domain.vodprovider.ports.out.VodProviderPersistencePort;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
@AllArgsConstructor
public class VodProviderPersistencePortImpl implements VodProviderPersistencePort {

    private final VodProviderJpaRepository vodProviderJpaRepository;

    @Override
    public List<VodProviderSubscription> findAll() {
        return vodProviderJpaRepository.findAll(Sort.by("name")).stream()
                .map(provider -> new VodProviderSubscription(
                        provider.getId(), provider.getName(), provider.getLogoPath(), provider.isSubscribed()))
                .toList();
    }

    @Override
    @Transactional
    public boolean updateSubscription(Long id, boolean subscribed) {
        return vodProviderJpaRepository.findById(id)
                .map(provider -> {
                    provider.setSubscribed(subscribed);
                    return true;
                })
                .orElse(false);
    }
}
