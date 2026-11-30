package com.matkon.gamelog.infrastructure.security;

import com.matkon.gamelog.domain.user.ports.out.UserSessionsPort;
import lombok.RequiredArgsConstructor;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class UserSessionsAdapter implements UserSessionsPort {

    private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;

    @Override
    public void endSessions(String username) {
        sessionRepository.findByPrincipalName(username).keySet().forEach(sessionRepository::deleteById);
    }

    @Override
    public void endSessionsExcept(String username, String keepSessionId) {
        sessionRepository.findByPrincipalName(username).keySet().stream()
                .filter(sessionId -> !sessionId.equals(keepSessionId))
                .forEach(sessionRepository::deleteById);
    }
}
