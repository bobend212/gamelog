package com.matkon.gamelog.api;

import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.infrastructure.common.database.VodProviderJpaRepository;
import com.matkon.gamelog.infrastructure.common.database.VodProviderSubscriptionJpaRepository;
import com.matkon.gamelog.infrastructure.game.database.GameEntity;
import com.matkon.gamelog.infrastructure.game.database.GameJpaRepository;
import com.matkon.gamelog.infrastructure.movie.database.MovieEntity;
import com.matkon.gamelog.infrastructure.movie.database.MovieJpaRepository;
import com.matkon.gamelog.infrastructure.tvshow.database.SeasonEntity;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowEntity;
import com.matkon.gamelog.infrastructure.tvshow.database.TVShowJpaRepository;
import com.matkon.gamelog.infrastructure.user.database.UserJpaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

import static com.matkon.gamelog.IntegrationTestHelper.familyUser;
import static com.matkon.gamelog.IntegrationTestHelper.runAs;
import static com.matkon.gamelog.IntegrationTestHelper.subscribeOnly;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class UserIsolationTest {

    private static final long IGDB_ID = 1942L;
    private static final long TMDB_ID = 1396L;
    private static final long NETFLIX = 8L;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserJpaRepository userJpaRepository;

    @Autowired
    UserDetailsService userDetailsService;

    @Autowired
    GameJpaRepository gameJpaRepository;

    @Autowired
    MovieJpaRepository movieJpaRepository;

    @Autowired
    TVShowJpaRepository tvShowJpaRepository;

    @Autowired
    VodProviderJpaRepository vodProviderJpaRepository;

    @Autowired
    VodProviderSubscriptionJpaRepository vodProviderSubscriptionJpaRepository;

    UserDetails family;
    Library admin;

    record Library(Long gameId, Long movieId, Long tvShowId, Long seasonId) {
    }

    @BeforeEach
    void setUp() {
        family = familyUser(userJpaRepository, userDetailsService);
        clearLibrary();
        runAs(family, this::clearLibrary);

        admin = createLibrary("Admin", GameStatus.PLAYING);
        runAs(family, () -> createLibrary("Family", GameStatus.WISHLIST));
    }

    @AfterEach
    void tearDown() {
        runAs(family, this::clearLibrary);
    }

    @Test
    void listsTest_shouldShowOnlyTheUsersOwnLibrary() throws Exception {
        mockMvc.perform(get("/api/games").with(user(family)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Family game"));
        mockMvc.perform(get("/api/games"))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Admin game"));
        mockMvc.perform(get("/api/tv-shows").with(user(family)))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Family show"));
        mockMvc.perform(get("/api/movies").with(user(family)))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Family movie"));
    }

    @Test
    void dashboardTest_shouldCountOnlyTheUsersOwnGames() throws Exception {
        mockMvc.perform(get("/api/games/dashboard").with(user(family)))
                .andExpect(jsonPath("$.stats.totalGames").value(1))
                .andExpect(jsonPath("$.stats.wishlisted").value(1))
                .andExpect(jsonPath("$.stats.playing").value(0));
        mockMvc.perform(get("/api/games/dashboard"))
                .andExpect(jsonPath("$.stats.totalGames").value(1))
                .andExpect(jsonPath("$.stats.playing").value(1));
    }

    @Test
    void entriesTest_shouldNotBeReadableNorChangeableByAnotherUser() throws Exception {
        mockMvc.perform(get("/api/tv-shows/{id}", admin.tvShowId()).with(user(family)))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/games/{id}", admin.gameId()).with(user(family))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\": 1.0}"))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/tv-shows/season/{id}/rate", admin.seasonId()).with(user(family))
                        .param("rating", "1"))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/tv-shows/season/{id}/watched", admin.seasonId()).with(user(family))
                        .param("count", "1"))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/games/{id}", admin.gameId()).with(user(family)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/movies/{id}", admin.movieId()).with(user(family)))
                .andExpect(status().isNotFound());
        mockMvc.perform(delete("/api/tv-shows/{id}", admin.tvShowId()).with(user(family)))
                .andExpect(status().isNotFound());

        GameEntity game = gameJpaRepository.findById(admin.gameId()).orElseThrow();
        assertNull(game.getRating());
        assertTrue(movieJpaRepository.existsById(admin.movieId()));
        SeasonEntity season = tvShowJpaRepository.findById(admin.tvShowId()).orElseThrow().getSeasons().iterator().next();
        assertNull(season.getRating());
        assertEquals(0, season.getWatchedCount());
    }

    @Test
    void cacheTest_shouldNotServeAnotherUsersCachedShow() throws Exception {
        mockMvc.perform(get("/api/tv-shows/{id}", admin.tvShowId()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/tv-shows/{id}", admin.tvShowId()).with(user(family)))
                .andExpect(status().isNotFound());
    }

    @Test
    void servicesTest_shouldBeSubscribedPerUser() throws Exception {
        subscribeOnly(vodProviderSubscriptionJpaRepository);

        mockMvc.perform(patch("/api/vod-providers/{id}", NETFLIX).with(user(family)).param("subscribed", "true"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/vod-providers").with(user(family)))
                .andExpect(jsonPath("$[?(@.id == 8)].subscribed").value(true));
        mockMvc.perform(get("/api/vod-providers"))
                .andExpect(jsonPath("$[?(@.id == 8)].subscribed").value(false));
        mockMvc.perform(get("/api/movies").with(user(family)).param("subscribed", "true"))
                .andExpect(jsonPath("$.content.length()").value(1));
        mockMvc.perform(get("/api/movies").param("subscribed", "true"))
                .andExpect(jsonPath("$.content.length()").value(0));
    }

    @Test
    void syncTest_shouldBeForbiddenForAUser() throws Exception {
        mockMvc.perform(patch("/api/sync/games/all").with(user(family)))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/sync/tv-shows/all").with(user(family)))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/sync/movies").with(user(family)))
                .andExpect(status().isForbidden());
    }

    private void clearLibrary() {
        gameJpaRepository.deleteAll();
        movieJpaRepository.deleteAll();
        tvShowJpaRepository.deleteAll();
        vodProviderSubscriptionJpaRepository.deleteAll();
    }

    private Library createLibrary(String owner, GameStatus gameStatus) {
        GameEntity game = new GameEntity();
        game.setIgdbId(IGDB_ID);
        game.setTitle(owner + " game");
        game.setStatus(gameStatus);
        gameJpaRepository.save(game);

        MovieEntity movie = new MovieEntity();
        movie.setTmdbId(TMDB_ID);
        movie.setTitle(owner + " movie");
        movie.setReleaseDate(LocalDate.of(2020, 1, 1));
        movie.setVodProviders(new HashSet<>(vodProviderJpaRepository.findAllById(List.of(NETFLIX))));
        movieJpaRepository.save(movie);

        TVShowEntity tvShow = new TVShowEntity();
        tvShow.setTmdbId(TMDB_ID);
        tvShow.setName(owner + " show");
        tvShow.setOriginalName(owner + " show");
        tvShow.setNumberOfEpisodes(5);
        tvShow.setNumberOfSeasons(1);
        tvShow.setTrackingType(TrackingType.WATCHING);
        SeasonEntity season = new SeasonEntity();
        season.setName("Season 1");
        season.setSeasonNumber(1);
        season.setAirDate(LocalDate.of(2020, 1, 1));
        season.setEpisodeCount(5);
        tvShow.addSeason(season);
        TVShowEntity savedShow = tvShowJpaRepository.save(tvShow);

        return new Library(game.getId(), movie.getId(), savedShow.getId(),
                savedShow.getSeasons().iterator().next().getId());
    }
}
