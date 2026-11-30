package com.matkon.gamelog.domain.user.ports.in;

public interface ChangeOwnPasswordUseCase {

    void changeOwnPassword(String username, String currentPassword, String newPassword, String keepSessionId);
}
