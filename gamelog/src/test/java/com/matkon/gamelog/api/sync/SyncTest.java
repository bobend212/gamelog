package com.matkon.gamelog.api.sync;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.domain.tvshow.sync.TVShowSyncStrategy;
import com.matkon.gamelog.infrastructure.movie.database.MovieEntity;
import com.matkon.gamelog.infrastructure.movie.database.MovieJpaRepository;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowEntity;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowJpaRepository;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.matkon.gamelog.IntegrationTestHelper.startWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.stopWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.wireMockServer;
import static com.matkon.gamelog.IntegrationTestHelper.wiremockProperties;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class SyncTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    CacheManager cacheManager;

    @Autowired
    MovieJpaRepository movieJpaRepository;

    @Autowired
    TVShowJpaRepository tvShowJpaRepository;

    @Autowired
    TVShowMapper tvShowMapper;

    @Autowired
    TVShowSyncStrategy tvShowSyncStrategy;

    @Autowired
    TransactionTemplate transactionTemplate;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        wiremockProperties(registry);
    }

    @BeforeAll
    static void beforeAll() {
        startWireMock();
    }

    @AfterAll
    static void afterAll() {
        stopWireMock();
    }

    @BeforeEach
    void setUp() {
        wireMockServer.resetAll();
        movieJpaRepository.deleteAll();
        tvShowJpaRepository.deleteAll();
    }

    @Test
    void cacheManagerShouldBeCaffeine() {
        assertInstanceOf(CaffeineCacheManager.class, cacheManager);
    }

    @Test
    void syncAllMovies_shouldEvictSingleMovieCache() throws Exception {
        MovieEntity movie = new MovieEntity();
        movie.setTmdbId(550L);
        movie.setTitle("Fight Club");
        movie.setVodProviders(new HashSet<>());
        movieJpaRepository.save(movie);
        stubMovieVodProviders();

        Cache cache = cacheManager.getCache("single_movie");
        cache.put(movie.getId(), "stale");

        mockMvc.perform(patch("/api/sync/movies"))
                .andExpect(status().isOk());

        assertNull(cache.get(movie.getId()));
    }

    @Test
    void syncAllMovies_shouldFetchOnlyVodProvidersForEveryMovie() throws Exception {
        for (long tmdbId = 600; tmdbId < 603; tmdbId++) {
            MovieEntity movie = new MovieEntity();
            movie.setTmdbId(tmdbId);
            movie.setTitle("Movie " + tmdbId);
            movie.setVodProviders(new HashSet<>());
            movieJpaRepository.save(movie);
        }
        stubMovieVodProviders();

        mockMvc.perform(patch("/api/sync/movies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemsProcessed").value(3))
                .andExpect(jsonPath("$.itemsUpdated").value(3));

        wireMockServer.verify(3, WireMock.getRequestedFor(urlPathMatching("/movie/\\d+/watch/providers")));
        wireMockServer.verify(0, WireMock.getRequestedFor(urlPathMatching("/movie/\\d+")));
        movieJpaRepository.findAll()
                .forEach(movie -> assertEquals(2, movie.getVodProviders().size()));
    }

    @Test
    void syncTVShows_shouldEvictSingleTVShowCache() throws Exception {
        Cache cache = cacheManager.getCache("single_tvShow");
        cache.put(1L, "stale");

        mockMvc.perform(patch("/api/sync/tv-shows")
                        .param("trackingType", "WATCHING"))
                .andExpect(status().isOk());

        assertNull(cache.get(1L));
    }

    @Test
    void syncTVShows_shouldNotOverwriteConcurrentTrackingTypeNorUpdatedAt() {
        LocalDateTime updatedAt = LocalDateTime.of(2020, 1, 1, 10, 0);
        TVShowEntity entity = new TVShowEntity();
        entity.setTmdbId(1399L);
        entity.setName("Old name");
        entity.setTrackingType(TrackingType.WATCHING);
        entity.setUpdatedAt(updatedAt);
        Long id = tvShowJpaRepository.save(entity).getId();

        TVShow staleSnapshot = tvShowMapper.mapTVShowEntityToTVShow(tvShowJpaRepository.findById(id).orElseThrow());

        TVShowEntity userEdit = tvShowJpaRepository.findById(id).orElseThrow();
        userEdit.setTrackingType(TrackingType.COMPLETED);
        tvShowJpaRepository.save(userEdit);

        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/tv/1399"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_tv_show_sync_response.json")));

        transactionTemplate.executeWithoutResult(status -> tvShowSyncStrategy.sync(List.of(staleSnapshot)));

        TVShowEntity afterSync = tvShowJpaRepository.findById(id).orElseThrow();
        assertAll(
                () -> assertEquals("Game of Thrones", afterSync.getName()),
                () -> assertEquals(TrackingType.COMPLETED, afterSync.getTrackingType()),
                () -> assertEquals(updatedAt, afterSync.getUpdatedAt())
        );
    }

    private void stubMovieVodProviders() {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+/watch/providers"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_vod_providers_save_response.json")));
    }
}
