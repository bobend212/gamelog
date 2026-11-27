package com.matkon.gamelog;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import com.matkon.gamelog.infrastructure.common.database.VodProviderEntity;
import com.matkon.gamelog.infrastructure.common.database.VodProviderJpaRepository;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;
import java.util.Set;

public final class IntegrationTestHelper {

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

    public static void subscribeOnly(VodProviderJpaRepository vodProviderJpaRepository, Long... providerIds) {
        Set<Long> subscribed = Set.of(providerIds);
        List<VodProviderEntity> providers = vodProviderJpaRepository.findAll();
        providers.forEach(provider -> provider.setSubscribed(subscribed.contains(provider.getId())));
        vodProviderJpaRepository.saveAll(providers);
    }

    public static String readJsonFile(String path, String fileName) {
        try {
            return Files.readString(Paths.get(path + fileName));
        } catch (IOException e) {
            throw new RuntimeException("Can not read a file: " + fileName, e);
        }
    }
}