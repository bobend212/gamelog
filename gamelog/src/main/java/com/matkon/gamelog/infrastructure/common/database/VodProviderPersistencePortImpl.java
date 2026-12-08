package com.matkon.gamelog.infrastructure.common.database;

import com.matkon.gamelog.domain.vodprovider.model.VodProviderSubscription;
import com.matkon.gamelog.domain.vodprovider.ports.out.VodProviderPersistencePort;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class VodProviderPersistencePortImpl implements VodProviderPersistencePort {

    private final VodProviderJpaRepository vodProviderJpaRepository;
    private final VodProviderSubscriptionJpaRepository vodProviderSubscriptionJpaRepository;

    @Override
    @Transactional(readOnly = true)
    public List<VodProviderSubscription> findAll() {
        Set<Long> subscribed = vodProviderSubscriptionJpaRepository.findAll().stream()
                .map(VodProviderSubscriptionEntity::getProviderId)
                .collect(Collectors.toSet());
        return vodProviderJpaRepository.findAll(Sort.by("name")).stream()
                .map(provider -> new VodProviderSubscription(
                        provider.getId(), provider.getName(), provider.getLogoPath(), subscribed.contains(provider.getId())))
                .toList();
    }

    @Override
    @Transactional
    public boolean updateSubscription(Long id, boolean subscribed) {
        if (!vodProviderJpaRepository.existsById(id)) {
            return false;
        }
        if (!subscribed) {
            vodProviderSubscriptionJpaRepository.deleteByProviderId(id);
        } else if (!vodProviderSubscriptionJpaRepository.existsByProviderId(id)) {
            vodProviderSubscriptionJpaRepository.save(new VodProviderSubscriptionEntity(id));
        }
        return true;
    }
}
