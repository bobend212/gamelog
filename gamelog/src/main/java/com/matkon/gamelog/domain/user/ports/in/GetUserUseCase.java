package com.matkon.gamelog.domain.user.ports.in;

import com.matkon.gamelog.domain.user.model.User;

public interface GetUserUseCase {

    User getUser(String username);
}
