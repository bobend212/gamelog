package com.matkon.gamelog.domain.user.ports.out;

public interface UserSessionsPort {

    void endSessions(String username);

    void endSessionsExcept(String username, String keepSessionId);
}
