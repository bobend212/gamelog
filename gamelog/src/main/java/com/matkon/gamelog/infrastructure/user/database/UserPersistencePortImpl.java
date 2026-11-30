package com.matkon.gamelog.infrastructure.user.database;

import com.matkon.gamelog.domain.user.model.User;
import com.matkon.gamelog.domain.user.model.UserSummary;
import com.matkon.gamelog.domain.user.ports.out.UserPersistencePort;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class UserPersistencePortImpl implements UserPersistencePort {

    private static final Object[] NO_ITEMS = {null, 0L, 0L, 0L};

    private final UserJpaRepository userJpaRepository;

    @Override
    public Optional<User> findByUsername(String username) {
        return userJpaRepository.findByUsernameIgnoreCase(username).map(UserPersistencePortImpl::toUser);
    }

    @Override
    public Optional<User> findById(Long id) {
        return userJpaRepository.findById(id).map(UserPersistencePortImpl::toUser);
    }

    @Override
    public boolean existsAny() {
        return userJpaRepository.count() > 0;
    }

    @Override
    public boolean existsByUsername(String username) {
        return userJpaRepository.existsByUsernameIgnoreCase(username);
    }

    @Override
    @Transactional
    public User save(User user) {
        UserEntity entity = user.id() == null
                ? new UserEntity(user.username(), user.passwordHash(), user.role(), user.enabled())
                : userJpaRepository.findById(user.id()).orElseThrow();
        entity.setPasswordHash(user.passwordHash());
        entity.setRole(user.role());
        entity.setEnabled(user.enabled());
        return toUser(userJpaRepository.save(entity));
    }

    @Override
    public void deleteById(Long id) {
        userJpaRepository.deleteById(id);
    }

    @Override
    public void updateLastLoginAt(String username, OffsetDateTime at) {
        userJpaRepository.updateLastLoginAt(username, at);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserSummary> findAllSummaries() {
        Map<Long, Object[]> itemsByUser = userJpaRepository.countLibraryItemsPerUser().stream()
                .collect(Collectors.toMap(row -> ((Number) row[0]).longValue(), Function.identity()));
        return userJpaRepository.findAll(Sort.by(Sort.Order.asc("username").ignoreCase())).stream()
                .map(user -> {
                    Object[] items = itemsByUser.getOrDefault(user.getId(), NO_ITEMS);
                    return new UserSummary(user.getId(), user.getUsername(), user.getRole(), user.isEnabled(),
                            user.getCreatedAt(), user.getLastLoginAt(), ((Number) items[1]).longValue(),
                            ((Number) items[2]).longValue(), ((Number) items[3]).longValue());
                })
                .toList();
    }

    private static User toUser(UserEntity entity) {
        return new User(entity.getId(), entity.getUsername(), entity.getPasswordHash(), entity.getRole(), entity.isEnabled());
    }
}
