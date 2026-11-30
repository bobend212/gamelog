package com.matkon.gamelog.domain.user.ports.out;

import com.matkon.gamelog.domain.user.model.User;

import java.util.Optional;

public interface UserPersistencePort {

    Optional<User> findByUsername(String username);

    boolean existsAny();

    User save(User user);
}
