package com.matkon.gamelog.domain.user.model;

public record User(Long id, String username, String passwordHash, Role role, boolean enabled) {
}
