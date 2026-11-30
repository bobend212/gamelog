package com.matkon.gamelog.infrastructure.common.database;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VodProviderSubscriptionJpaRepository extends JpaRepository<VodProviderSubscriptionEntity, Long> {

    boolean existsByProviderId(Long providerId);

    void deleteByProviderId(Long providerId);
}
