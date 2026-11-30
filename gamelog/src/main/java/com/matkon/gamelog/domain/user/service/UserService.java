package com.matkon.gamelog.domain.user.service;

import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.domain.user.model.Role;
import com.matkon.gamelog.domain.user.model.User;
import com.matkon.gamelog.domain.user.ports.in.CreateInitialAdminUseCase;
import com.matkon.gamelog.domain.user.ports.in.GetUserUseCase;
import com.matkon.gamelog.domain.user.ports.out.UserPersistencePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService implements GetUserUseCase, CreateInitialAdminUseCase {

    private final UserPersistencePort userPersistencePort;
    private final PasswordEncoder passwordEncoder;

    @Override
    public User getUser(String username) {
        return userPersistencePort.findByUsername(username)
                .orElseThrow(() -> new ItemNotFoundException("User '%s' not found".formatted(username)));
    }

    @Override
    public void createInitialAdmin(String username, String password) {
        if (userPersistencePort.existsAny()) {
            return;
        }
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException(
                    "There are no users yet, an admin username and password are required to create the first account");
        }
        User admin = userPersistencePort.save(
                new User(null, username.strip(), passwordEncoder.encode(password), Role.ADMIN, true));
        log.info("Admin account '{}' created", admin.username());
    }
}
