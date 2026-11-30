package com.matkon.gamelog.domain.user.ports.in;

public interface CreateInitialAdminUseCase {

    void createInitialAdmin(String username, String password);
}
