package com.matkon.gamelog.infrastructure.user;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.admin")
public record AdminAccountProperties(String username, String password) {
}
