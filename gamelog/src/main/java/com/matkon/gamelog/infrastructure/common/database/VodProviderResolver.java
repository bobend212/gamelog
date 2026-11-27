package com.matkon.gamelog.infrastructure.common.database;

import com.matkon.gamelog.domain.common.model.VodProvider;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class VodProviderResolver {

    private final VodProviderJpaRepository vodProviderJpaRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public Set<VodProviderEntity> resolve(Set<VodProvider> providers) {
        if (providers == null) {
            return new HashSet<>();
        }
        Map<Long, VodProviderEntity> known = vodProviderJpaRepository.findAllById(
                        providers.stream().map(VodProvider::id).toList()).stream()
                .collect(Collectors.toMap(VodProviderEntity::getId, Function.identity()));
        Set<VodProviderEntity> resolved = new HashSet<>();
        providers.forEach(provider -> {
            VodProviderEntity entity = known.get(provider.id());
            if (entity == null) {
                resolved.add(vodProviderJpaRepository.save(
                        new VodProviderEntity(provider.id(), provider.name(), provider.logoPath(), false)));
            } else {
                entity.setName(provider.name());
                entity.setLogoPath(provider.logoPath());
                resolved.add(entity);
            }
        });
        return resolved;
    }
}
