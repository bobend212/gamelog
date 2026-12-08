package com.matkon.gamelog.domain.user.ports.in;

public interface DeleteUserUseCase {

    void deleteUser(Long id, String actingUsername);
}
