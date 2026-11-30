package com.matkon.gamelog;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.matkon.gamelog.domain.user.model.Role;
import com.matkon.gamelog.infrastructure.common.database.VodProviderSubscriptionEntity;
import com.matkon.gamelog.infrastructure.common.database.VodProviderSubscriptionJpaRepository;
import com.matkon.gamelog.infrastructure.user.database.UserEntity;
import com.matkon.gamelog.infrastructure.user.database.UserJpaRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public final class IntegrationTestHelper {

    public static final String ADMIN_USERNAME = "admin";
    public static final String FAMILY_USERNAME = "family";
    public static final String RESPONSE_FILES_PATH = "src/test/resources/__files/response/";
    public static final String GAMES_API_URL = "/api/games";
    public static final String MOVIES_API_URL = "/api/movies";
    public static final String IGDB_API_PATH = "/igdb";
    public static final String IGDB_TOKEN_PATH = "/oauth2/token";

    public static WireMockServer wireMockServer;

    public static void startWireMock() {
        wireMockServer = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        wireMockServer.start();
    }

    public static void stopWireMock() {
        wireMockServer.stop();
    }

    @DynamicPropertySource
    public static void wiremockProperties(DynamicPropertyRegistry registry) {
        registry.add("tmdb.api.url", () -> "http://localhost:" + wireMockServer.port());
        registry.add("igdb.api.base-url", () -> "http://localhost:" + wireMockServer.port() + IGDB_API_PATH);
        registry.add("igdb.auth.token-url", () -> "http://localhost:" + wireMockServer.port() + IGDB_TOKEN_PATH);
    }

    public static void subscribeOnly(VodProviderSubscriptionJpaRepository subscriptionJpaRepository, Long... providerIds) {
        subscriptionJpaRepository.deleteAll();
        subscriptionJpaRepository.saveAll(Arrays.stream(providerIds).map(VodProviderSubscriptionEntity::new).toList());
    }

    public static UserDetails familyUser(UserJpaRepository userJpaRepository, UserDetailsService userDetailsService) {
        if (userJpaRepository.findByUsernameIgnoreCase(FAMILY_USERNAME).isEmpty()) {
            userJpaRepository.save(new UserEntity(null, FAMILY_USERNAME, "{noop}unused", Role.USER, true));
        }
        return userDetailsService.loadUserByUsername(FAMILY_USERNAME);
    }

    public static void runAs(UserDetails user, Runnable action) {
        SecurityContext previous = SecurityContextHolder.getContext();
        SecurityContextHolder.setContext(new SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated(user, null, user.getAuthorities())));
        try {
            action.run();
        } finally {
            SecurityContextHolder.setContext(previous);
        }
    }

    public static String readJsonFile(String path, String fileName) {
        try {
            return Files.readString(Paths.get(path + fileName));
        } catch (IOException e) {
            throw new RuntimeException("Can not read a file: " + fileName, e);
        }
    }
}
