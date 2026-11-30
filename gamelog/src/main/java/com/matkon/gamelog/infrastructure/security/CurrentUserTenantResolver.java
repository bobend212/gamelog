package com.matkon.gamelog.infrastructure.security;

import com.matkon.gamelog.domain.common.ports.out.UserScopePort;
import org.hibernate.context.spi.CurrentTenantIdentifierResolver;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.function.Supplier;

@Component
public class CurrentUserTenantResolver implements CurrentTenantIdentifierResolver<Long>, UserScopePort {

    private static final Long ALL_USERS = -1L;
    private static final Long NO_USER = 0L;

    private final ThreadLocal<Boolean> acrossAllUsers = ThreadLocal.withInitial(() -> false);

    @Override
    public Long resolveCurrentTenantIdentifier() {
        if (acrossAllUsers.get()) {
            return ALL_USERS;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user
                ? user.getId()
                : NO_USER;
    }

    @Override
    public boolean validateExistingCurrentSessions() {
        return false;
    }

    @Override
    public boolean isRoot(Long tenantId) {
        return ALL_USERS.equals(tenantId);
    }

    @Override
    public <T> T acrossAllUsers(Supplier<T> action) {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Work across all users has to start outside of a transaction");
        }
        acrossAllUsers.set(true);
        try {
            return action.get();
        } finally {
            acrossAllUsers.remove();
        }
    }
}
