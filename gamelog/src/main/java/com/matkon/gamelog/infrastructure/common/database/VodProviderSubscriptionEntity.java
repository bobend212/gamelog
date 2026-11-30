package com.matkon.gamelog.infrastructure.common.database;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.TenantId;

@Entity
@Table(name = "vod_provider_subscriptions")
@NoArgsConstructor
@Getter
@Setter
public class VodProviderSubscriptionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @TenantId
    private Long userId;

    private Long providerId;

    public VodProviderSubscriptionEntity(Long providerId) {
        this.providerId = providerId;
    }
}
