package com.matkon.gamelog.domain.user.ports.out;

import com.matkon.gamelog.domain.user.model.User;
import com.matkon.gamelog.domain.user.model.UserSummary;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface UserPersistencePort {

    Optional<User> findByUsername(String username);

    Optional<User> findById(Long id);

    boolean existsAny();

    boolean existsByUsername(String username);

    User save(User user);

    void deleteById(Long id);

    void updateLastLoginAt(String username, OffsetDateTime at);

    List<UserSummary> findAllSummaries();
}
