package com.matkon.gamelog.domain.user.ports.in;

public interface SetUserPasswordUseCase {

    void setPassword(Long id, String password, String actingUsername);
}
