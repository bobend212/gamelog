package com.matkon.gamelog.domain.user.service;

import com.matkon.gamelog.common.exception.UserAlreadyExistsException;
import com.matkon.gamelog.domain.user.model.Role;
import com.matkon.gamelog.domain.user.model.User;
import com.matkon.gamelog.domain.user.ports.out.UserPersistencePort;
import com.matkon.gamelog.domain.user.ports.out.UserSessionsPort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private static final User OWNER = new User(1L, "owner", "{noop}secret", Role.ADMIN, true);
    private static final User FAMILY = new User(2L, "family", "{noop}secret", Role.USER, true);

    private final UserPersistencePort userPersistencePort = mock(UserPersistencePort.class);
    private final UserSessionsPort userSessionsPort = mock(UserSessionsPort.class);
    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private final UserService userService = new UserService(userPersistencePort, userSessionsPort, passwordEncoder);

    @Test
    void createInitialAdminTest_shouldCreateAnAdminWithAHashedPasswordWhenThereAreNoUsers() {
        when(userPersistencePort.existsAny()).thenReturn(false);
        when(userPersistencePort.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        userService.createInitialAdmin(" owner ", "secret");

        User admin = savedUser();
        assertEquals("owner", admin.username());
        assertEquals(Role.ADMIN, admin.role());
        assertTrue(admin.enabled());
        assertNotEquals("secret", admin.passwordHash());
        assertTrue(passwordEncoder.matches("secret", admin.passwordHash()));
    }

    @Test
    void createInitialAdminTest_shouldDoNothingWhenUsersExist() {
        when(userPersistencePort.existsAny()).thenReturn(true);

        userService.createInitialAdmin("owner", "secret");

        verify(userPersistencePort, never()).save(any());
    }

    @Test
    void createInitialAdminTest_shouldFailWithoutCredentialsWhenThereAreNoUsers() {
        when(userPersistencePort.existsAny()).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> userService.createInitialAdmin("", ""));
        assertThrows(IllegalArgumentException.class, () -> userService.createInitialAdmin("owner", null));
        verify(userPersistencePort, never()).save(any());
    }

    @Test
    void createUserTest_shouldRejectATakenUsername() {
        when(userPersistencePort.existsByUsername("Family")).thenReturn(true);

        assertThrows(UserAlreadyExistsException.class, () -> userService.createUser("Family", "password", Role.USER));
        verify(userPersistencePort, never()).save(any());
    }

    @Test
    void updateAccessTest_shouldBlockAnotherUserAndEndTheirSessions() {
        when(userPersistencePort.findById(2L)).thenReturn(Optional.of(FAMILY));

        userService.updateAccess(2L, Role.USER, false, "owner");

        assertFalse(savedUser().enabled());
        verify(userSessionsPort).endSessions("family");
    }

    @Test
    void updateAccessTest_shouldKeepSessionsWhenNothingChanges() {
        when(userPersistencePort.findById(2L)).thenReturn(Optional.of(FAMILY));

        userService.updateAccess(2L, Role.USER, true, "owner");

        verify(userSessionsPort, never()).endSessions(anyString());
    }

    @Test
    void updateAccessTest_shouldNotLetTheAdminChangeThemselves() {
        when(userPersistencePort.findById(1L)).thenReturn(Optional.of(OWNER));

        assertThrows(IllegalArgumentException.class, () -> userService.updateAccess(1L, Role.USER, true, "OWNER"));
        verify(userPersistencePort, never()).save(any());
    }

    @Test
    void setPasswordTest_shouldHashTheNewPasswordAndEndSessions() {
        when(userPersistencePort.findById(2L)).thenReturn(Optional.of(FAMILY));

        userService.setPassword(2L, "new-password", "owner");

        assertTrue(passwordEncoder.matches("new-password", savedUser().passwordHash()));
        verify(userSessionsPort).endSessions("family");
    }

    @Test
    void deleteUserTest_shouldEndSessionsAndDeleteAnotherUser() {
        when(userPersistencePort.findById(2L)).thenReturn(Optional.of(FAMILY));

        userService.deleteUser(2L, "owner");

        verify(userSessionsPort).endSessions("family");
        verify(userPersistencePort).deleteById(2L);
    }

    @Test
    void deleteUserTest_shouldNotLetTheAdminDeleteThemselves() {
        when(userPersistencePort.findById(1L)).thenReturn(Optional.of(OWNER));

        assertThrows(IllegalArgumentException.class, () -> userService.deleteUser(1L, "owner"));
        verify(userPersistencePort, never()).deleteById(anyLong());
    }

    @Test
    void changeOwnPasswordTest_shouldRequireTheCurrentPasswordAndKeepThisSession() {
        User family = new User(2L, "family", passwordEncoder.encode("old-password"), Role.USER, true);
        when(userPersistencePort.findByUsername("family")).thenReturn(Optional.of(family));

        assertThrows(IllegalArgumentException.class,
                () -> userService.changeOwnPassword("family", "wrong-password", "new-password", "this-session"));
        verify(userPersistencePort, never()).save(any());

        userService.changeOwnPassword("family", "old-password", "new-password", "this-session");

        assertTrue(passwordEncoder.matches("new-password", savedUser().passwordHash()));
        verify(userSessionsPort).endSessionsExcept("family", "this-session");
    }

    private User savedUser() {
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userPersistencePort).save(saved.capture());
        return saved.getValue();
    }
}
