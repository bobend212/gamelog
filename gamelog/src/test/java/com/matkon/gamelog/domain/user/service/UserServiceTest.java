package com.matkon.gamelog.domain.user.service;

import com.matkon.gamelog.domain.user.model.Role;
import com.matkon.gamelog.domain.user.model.User;
import com.matkon.gamelog.domain.user.ports.out.UserPersistencePort;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceTest {

    private final UserPersistencePort userPersistencePort = mock(UserPersistencePort.class);
    private final PasswordEncoder passwordEncoder = PasswordEncoderFactories.createDelegatingPasswordEncoder();
    private final UserService userService = new UserService(userPersistencePort, passwordEncoder);

    @Test
    void createInitialAdminTest_shouldCreateAnAdminWithAHashedPasswordWhenThereAreNoUsers() {
        when(userPersistencePort.existsAny()).thenReturn(false);
        when(userPersistencePort.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        userService.createInitialAdmin(" owner ", "secret");

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userPersistencePort).save(saved.capture());
        User admin = saved.getValue();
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
}
