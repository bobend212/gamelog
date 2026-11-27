package com.matkon.gamelog.infrastructure.common.database;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface VodProviderJpaRepository extends JpaRepository<VodProviderEntity, Long> {
}
