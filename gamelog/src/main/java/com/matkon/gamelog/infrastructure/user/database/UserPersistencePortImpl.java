package com.matkon.gamelog.infrastructure.user.database;

import com.matkon.gamelog.domain.user.model.User;
import com.matkon.gamelog.domain.user.ports.out.UserPersistencePort;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@AllArgsConstructor
public class UserPersistencePortImpl implements UserPersistencePort {

    private final UserJpaRepository userJpaRepository;

    @Override
    public Optional<User> findByUsername(String username) {
        return userJpaRepository.findByUsernameIgnoreCase(username).map(UserPersistencePortImpl::toUser);
    }

    @Override
    public boolean existsAny() {
        return userJpaRepository.count() > 0;
    }

    @Override
    public User save(User user) {
        return toUser(userJpaRepository.save(
                new UserEntity(user.id(), user.username(), user.passwordHash(), user.role(), user.enabled())));
    }

    private static User toUser(UserEntity entity) {
        return new User(entity.getId(), entity.getUsername(), entity.getPasswordHash(), entity.getRole(), entity.isEnabled());
    }
}
