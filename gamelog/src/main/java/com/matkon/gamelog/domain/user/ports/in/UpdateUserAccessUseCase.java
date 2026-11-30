package com.matkon.gamelog.domain.user.ports.in;

import com.matkon.gamelog.domain.user.model.Role;

public interface UpdateUserAccessUseCase {

    void updateAccess(Long id, Role role, boolean enabled, String actingUsername);
}
