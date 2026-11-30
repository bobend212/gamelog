package com.matkon.gamelog.domain.user.ports.in;

import com.matkon.gamelog.domain.user.model.UserSummary;

import java.util.List;

public interface ListUsersUseCase {

    List<UserSummary> listUsers();
}
