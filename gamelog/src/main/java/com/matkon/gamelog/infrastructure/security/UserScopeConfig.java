package com.matkon.gamelog.infrastructure.security;

import org.hibernate.cfg.AvailableSettings;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.KeyGenerator;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.cache.interceptor.SimpleKeyGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class UserScopeConfig {

    @Bean
    HibernatePropertiesCustomizer tenantResolverCustomizer(CurrentUserTenantResolver currentUserTenantResolver) {
        return properties -> properties.put(AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER, currentUserTenantResolver);
    }

    @Bean
    CachingConfigurer userScopedCacheKeys(CurrentUserTenantResolver currentUserTenantResolver) {
        return new CachingConfigurer() {
            @Override
            public KeyGenerator keyGenerator() {
                return (target, method, params) -> new SimpleKey(
                        currentUserTenantResolver.resolveCurrentTenantIdentifier(), SimpleKeyGenerator.generateKey(params));
            }
        };
    }
}
