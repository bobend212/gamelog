package com.matkon.gamelog.domain.user.ports.in;

import com.matkon.gamelog.domain.user.model.Role;

public interface CreateUserUseCase {

    void createUser(String username, String password, Role role);
}
