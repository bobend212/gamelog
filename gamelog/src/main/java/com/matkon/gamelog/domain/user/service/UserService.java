package com.matkon.gamelog.domain.user.service;

import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.common.exception.UserAlreadyExistsException;
import com.matkon.gamelog.domain.user.model.Role;
import com.matkon.gamelog.domain.user.model.User;
import com.matkon.gamelog.domain.user.model.UserSummary;
import com.matkon.gamelog.domain.user.ports.in.ChangeOwnPasswordUseCase;
import com.matkon.gamelog.domain.user.ports.in.CreateInitialAdminUseCase;
import com.matkon.gamelog.domain.user.ports.in.CreateUserUseCase;
import com.matkon.gamelog.domain.user.ports.in.DeleteUserUseCase;
import com.matkon.gamelog.domain.user.ports.in.GetUserUseCase;
import com.matkon.gamelog.domain.user.ports.in.ListUsersUseCase;
import com.matkon.gamelog.domain.user.ports.in.RecordLoginUseCase;
import com.matkon.gamelog.domain.user.ports.in.SetUserPasswordUseCase;
import com.matkon.gamelog.domain.user.ports.in.UpdateUserAccessUseCase;
import com.matkon.gamelog.domain.user.ports.out.UserPersistencePort;
import com.matkon.gamelog.domain.user.ports.out.UserSessionsPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService implements GetUserUseCase, CreateInitialAdminUseCase, ListUsersUseCase, CreateUserUseCase,
        UpdateUserAccessUseCase, SetUserPasswordUseCase, DeleteUserUseCase, RecordLoginUseCase, ChangeOwnPasswordUseCase {

    private final UserPersistencePort userPersistencePort;
    private final UserSessionsPort userSessionsPort;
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

    @Override
    public List<UserSummary> listUsers() {
        return userPersistencePort.findAllSummaries();
    }

    @Override
    public void createUser(String username, String password, Role role) {
        if (userPersistencePort.existsByUsername(username)) {
            throw new UserAlreadyExistsException(username);
        }
        userPersistencePort.save(new User(null, username, passwordEncoder.encode(password), role, true));
        log.info("User '{}' created with role {}", username, role);
    }

    @Override
    public void updateAccess(Long id, Role role, boolean enabled, String actingUsername) {
        User user = findOtherUser(id, actingUsername, "You cannot change your own role or block yourself.");
        userPersistencePort.save(new User(user.id(), user.username(), user.passwordHash(), role, enabled));
        if (user.role() != role || user.enabled() != enabled) {
            userSessionsPort.endSessions(user.username());
        }
    }

    @Override
    public void setPassword(Long id, String password, String actingUsername) {
        User user = findOtherUser(id, actingUsername, "You cannot reset your own password here.");
        userPersistencePort.save(new User(user.id(), user.username(), passwordEncoder.encode(password), user.role(), user.enabled()));
        userSessionsPort.endSessions(user.username());
    }

    @Override
    public void deleteUser(Long id, String actingUsername) {
        User user = findOtherUser(id, actingUsername, "You cannot delete your own account.");
        userSessionsPort.endSessions(user.username());
        userPersistencePort.deleteById(user.id());
        log.info("User '{}' deleted with their library", user.username());
    }

    @Override
    public void changeOwnPassword(String username, String currentPassword, String newPassword, String keepSessionId) {
        User user = getUser(username);
        if (!passwordEncoder.matches(currentPassword, user.passwordHash())) {
            throw new IllegalArgumentException("Your current password is wrong.");
        }
        userPersistencePort.save(new User(user.id(), user.username(), passwordEncoder.encode(newPassword), user.role(), user.enabled()));
        userSessionsPort.endSessionsExcept(user.username(), keepSessionId);
    }

    @Override
    public void recordLogin(String username) {
        userPersistencePort.updateLastLoginAt(username, OffsetDateTime.now());
    }

    private User findOtherUser(Long id, String actingUsername, String selfMessage) {
        User user = userPersistencePort.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("User with ID '%s' not found".formatted(id)));
        if (user.username().equalsIgnoreCase(actingUsername)) {
            throw new IllegalArgumentException(selfMessage);
        }
        return user;
    }
}
