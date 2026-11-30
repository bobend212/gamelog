package com.matkon.gamelog.api.movie;

import com.github.tomakehurst.wiremock.client.WireMock;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.infrastructure.common.database.VodProviderJpaRepository;
import com.matkon.gamelog.infrastructure.common.database.VodProviderSubscriptionJpaRepository;
import com.matkon.gamelog.infrastructure.movie.database.GenreJpaRepository;
import com.matkon.gamelog.infrastructure.movie.database.MovieEntity;
import com.matkon.gamelog.infrastructure.movie.database.MovieJpaRepository;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching;
import static com.matkon.gamelog.IntegrationTestHelper.MOVIES_API_URL;
import static com.matkon.gamelog.IntegrationTestHelper.RESPONSE_FILES_PATH;
import static com.matkon.gamelog.IntegrationTestHelper.readJsonFile;
import static com.matkon.gamelog.IntegrationTestHelper.startWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.stopWireMock;
import static com.matkon.gamelog.IntegrationTestHelper.subscribeOnly;
import static com.matkon.gamelog.IntegrationTestHelper.wireMockServer;
import static com.matkon.gamelog.IntegrationTestHelper.wiremockProperties;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class MovieControllerTest {

    private static final String SAVE_DETAILS = "watch/providers,release_dates,translations";

    public static final OffsetDateTime MOCK_DATE = OffsetDateTime.of(2023, 2, 9, 10, 10, 10, 0, ZoneOffset.ofHours(1));

    @Autowired
    MockMvc mockMvc;

    @Autowired
    MovieJpaRepository movieJpaRepository;

    @Autowired
    GenreJpaRepository genreJpaRepository;

    @Autowired
    VodProviderJpaRepository vodProviderJpaRepository;

    @Autowired
    VodProviderSubscriptionJpaRepository vodProviderSubscriptionJpaRepository;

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
        subscribeOnly(vodProviderSubscriptionJpaRepository);

        MovieEntity me1 = createMovie(1L, "Wiedźmin", "The Wither", LocalDate.of(2015, 5, 19),
                "Released", "/1s4OrFrEOpP3Pb89ETNxSDQyvQX.jpg", Set.of("Horror", "Fantasy"), Set.of(8L, 1899L));

        MovieEntity me2 = createMovie(2L, "Paranormalna misja", "Paranormal Mission", LocalDate.of(2025, 3, 12),
                "Released", "/x8TdWFrEOpMaPb8AENSxGvQyvC9.jpg", Set.of("Horror", "Thriller"), Set.of(8L, 119L));

        MovieEntity me3 = createMovie(3L, "Bugonia", "Bugonia", LocalDate.of(2025, 6, 7),
                "In Production", "/bugonia987sdsa3.jpg", Set.of("Sci-Fi", "Tajemnica"), Set.of(1899L, 337L));

        MovieEntity me4 = createMovie(4L, "Jurassic World: Odrodzenie", "Jurassic World: Rebirth", LocalDate.of(2025, 7, 14),
                "Released", "/jwrebirthpl54fd.jpg", Set.of("Akcja"), Set.of());

        movieJpaRepository.saveAll(List.of(me1, me2, me3, me4));
    }

    @Test
    void getMoviesTest_all() throws Exception {
        // when
        MvcResult result = mockMvc.perform(get(MOVIES_API_URL)
                        .param("page", "0")
                        .param("size", "10")
                        .param("search", ""))
                .andExpect(status().isOk())
                .andReturn();

        // then
        String actualResponse = result.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "getMovies_all_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);
    }

    @Test
    void getSingleMovieTest() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo("translations,videos,images"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_get_movie_details.json")));

        MovieEntity movie = findByTitle("Wiedźmin").orElseThrow();

        MvcResult result = mockMvc.perform(get(MOVIES_API_URL + "/{movieId}", movie.getId()))
                .andExpect(status().isOk())
                .andReturn();

        String actualResponse = result.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "getSingleMovie_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);
        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathMatching("/movie/.*")));
    }

    @Test
    void getSingleMovieTest_shouldReturnEnglishOverviewAndGenresInOriginalLanguage() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo("translations,videos,images"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_get_movie_details.json")));
        MovieEntity movie = findByTitle("Bugonia").orElseThrow();

        mockMvc.perform(get(MOVIES_API_URL + "/{movieId}", movie.getId()).param("language", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview").value(startsWith("A gothic tale of obsession")))
                .andExpect(jsonPath("$.genres", containsInAnyOrder("Science Fiction", "Mystery")));

        mockMvc.perform(get(MOVIES_API_URL + "/{movieId}", movie.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview").value(startsWith("Niemcy, XIX wiek.")))
                .andExpect(jsonPath("$.genres", containsInAnyOrder("Sci-Fi", "Tajemnica")));
    }

    @Test
    void getSingleMovieTest_shouldFallBackToEnglishOverviewWithoutPolishOne() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"runtime": 100, "translations": {"translations": [
                                  {"iso_639_1": "pl", "iso_3166_1": "PL", "data": {"title": "", "overview": ""}},
                                  {"iso_639_1": "en", "iso_3166_1": "US", "data": {"title": "No Mercy", "overview": "English only."}}]}}
                                """)));
        MovieEntity movie = findByTitle("Wiedźmin").orElseThrow();

        mockMvc.perform(get(MOVIES_API_URL + "/{movieId}", movie.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overview").value("English only."));
    }

    @Test
    void getSingleMovieTest_shouldPickNewestOfficialEnglishYouTubeTrailerAndTextlessBackdropsFirst() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("include_image_language", equalTo("null,en"))
                .withQueryParam("include_video_language", equalTo("en,pl"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"runtime": 100, "translations": {"translations": []},
                                 "videos": {"results": [
                                   {"key": "polish-trailer", "iso_639_1": "pl", "site": "YouTube", "type": "Trailer",
                                    "official": true, "published_at": "2024-05-01T00:00:00.000Z"},
                                   {"key": "teaser", "iso_639_1": "en", "site": "YouTube", "type": "Teaser",
                                    "official": true, "published_at": "2024-03-01T00:00:00.000Z"},
                                   {"key": "fan-trailer", "iso_639_1": "en", "site": "YouTube", "type": "Trailer",
                                    "official": false, "published_at": "2024-02-01T00:00:00.000Z"},
                                   {"key": "vimeo-trailer", "iso_639_1": "en", "site": "Vimeo", "type": "Trailer",
                                    "official": true, "published_at": "2024-02-01T00:00:00.000Z"},
                                   {"key": "first-trailer", "iso_639_1": "en", "site": "YouTube", "type": "Trailer",
                                    "official": true, "published_at": "2023-05-01T00:00:00.000Z"},
                                   {"key": "final-trailer", "iso_639_1": "en", "site": "YouTube", "type": "Trailer",
                                    "official": true, "published_at": "2023-12-01T00:00:00.000Z"},
                                   {"key": "clip", "iso_639_1": "en", "site": "YouTube", "type": "Clip",
                                    "official": true, "published_at": "2024-04-01T00:00:00.000Z"}]},
                                 "images": {"backdrops": [
                                   {"file_path": "/titled.jpg", "iso_639_1": "en", "vote_average": 9.0},
                                   {"file_path": "/textless-low.jpg", "iso_639_1": null, "vote_average": 4.0},
                                   {"file_path": "/textless-high.jpg", "iso_639_1": null, "vote_average": 6.0}]}}
                                """)));
        MovieEntity movie = findByTitle("Wiedźmin").orElseThrow();

        mockMvc.perform(get(MOVIES_API_URL + "/{movieId}", movie.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trailerKey").value("final-trailer"))
                .andExpect(jsonPath("$.backdrops", contains("/textless-high.jpg", "/textless-low.jpg", "/titled.jpg")));
    }

    @Test
    void getSingleMovieTest_shouldPreferEnglishTeaserOverPolishTrailer() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"runtime": 100, "translations": {"translations": []},
                                 "videos": {"results": [
                                   {"key": "clip", "iso_639_1": "en", "site": "YouTube", "type": "Clip",
                                    "official": true, "published_at": "2024-04-01T00:00:00.000Z"},
                                   {"key": "polish-trailer", "iso_639_1": "pl", "site": "YouTube", "type": "Trailer",
                                    "official": true, "published_at": "2024-05-01T00:00:00.000Z"},
                                   {"key": "teaser", "iso_639_1": "en", "site": "YouTube", "type": "Teaser",
                                    "official": true, "published_at": "2024-03-01T00:00:00.000Z"}]}}
                                """)));
        MovieEntity movie = findByTitle("Wiedźmin").orElseThrow();

        mockMvc.perform(get(MOVIES_API_URL + "/{movieId}", movie.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trailerKey").value("teaser"))
                .andExpect(jsonPath("$.backdrops").isEmpty());
    }

    @Test
    public void searchMoviesTest() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/search/movie"))
                .withQueryParam("query", equalTo("bugonia"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_search_movies_response.json")));

        MvcResult mvcResult = mockMvc.perform(get(MOVIES_API_URL + "/search")
                        .param("query", "bugonia"))
                .andExpect(status().isOk())
                .andReturn();

        String actualResponse = mvcResult.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "searchMovie_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);
    }

    @Test
    public void searchMoviesTest_shouldReturnEmptyListWhenNothingFound() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/search/movie"))
                .withQueryParam("query", equalTo("non-existing-title"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"page\": 1, \"results\": []}")));

        mockMvc.perform(MockMvcRequestBuilders.get(MOVIES_API_URL + "/search")
                        .param("query", "non-existing-title"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    public void saveMovieTest() throws Exception {
        Long tmdbId = 5001L;

        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo(SAVE_DETAILS))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_get_movie_save_response.json")));

        MvcResult mvcResult = mockMvc.perform(post(MOVIES_API_URL + "/{tmdbId}", tmdbId))
                .andExpect(status().isCreated())
                .andReturn();

        String actualResponse = mvcResult.getResponse().getContentAsString();
        String expectedResponse = readJsonFile(RESPONSE_FILES_PATH, "saveMovie_response.json");

        JSONAssert.assertEquals(expectedResponse, actualResponse, JSONCompareMode.LENIENT);
        wireMockServer.verify(1, WireMock.getRequestedFor(urlPathMatching("/movie/.*")));
        assertEquals("/pbpMk2JmcoNnQwx5JGpXngfoWtp.jpg", vodProviderJpaRepository.findById(8L).orElseThrow().getLogoPath());
    }

    @Test
    void saveMovieTest_shouldUseEnglishTitleWithoutPolishTranslation() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo(SAVE_DETAILS))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 5004, "title": "용서는 없다", "original_title": "용서는 없다",
                                 "translations": {"translations": [
                                   {"iso_639_1": "en", "iso_3166_1": "US", "data": {"title": "No Mercy"}}]}}
                                """)));

        mockMvc.perform(post(MOVIES_API_URL + "/{tmdbId}", 5004L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("No Mercy"))
                .andExpect(jsonPath("$.originalTitle").value("용서는 없다"));
    }

    @Test
    void saveMovieTest_shouldUseOriginalTitleOfPolishMovieWithoutPolishTranslation() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo(SAVE_DETAILS))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 5005, "title": "Green Border", "original_title": "Zielona granica",
                                 "original_language": "pl",
                                 "translations": {"translations": [
                                   {"iso_639_1": "pl", "iso_3166_1": "PL", "data": {"title": ""}},
                                   {"iso_639_1": "en", "iso_3166_1": "US", "data": {"title": "Green Border"}}]}}
                                """)));

        mockMvc.perform(post(MOVIES_API_URL + "/{tmdbId}", 5005L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Zielona granica"))
                .andExpect(jsonPath("$.originalTitle").value("Zielona granica"));
    }

    @Test
    public void saveMovieTest_shouldThrowMovieAlreadyExistException() throws Exception {

        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_get_movie_save_response.json")));

        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+/watch/providers"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_vod_providers_save_response.json")));

        mockMvc.perform(post(MOVIES_API_URL + "/{tmdbId}", 1L))
                .andExpect(status().isConflict())
                .andReturn();
    }

    @Test
    void saveMovieTest_shouldReturnNotFoundWhenTmdbReturns404() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/movie/999999"))
                .willReturn(aResponse().withStatus(404)));

        mockMvc.perform(post(MOVIES_API_URL + "/{tmdbId}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Item not found in external API."));
    }

    @Test
    void deleteMovieTest() throws Exception {
        // given
        MovieEntity movieEntity = findByTitle("Wiedźmin").orElseThrow();
        Long movieId = movieEntity.getId();

        // when & then
        mockMvc.perform(delete(MOVIES_API_URL + "/{id}", movieId))
                .andExpect(status().isNoContent());

        Optional<MovieEntity> deletedMovie = movieJpaRepository.findById(movieId);
        assertFalse(deletedMovie.isPresent());
    }

    @Test
    void deleteMovieTest_shouldReturnNotFound() throws Exception {
        // given
        Long nonExistentId = 99999L;

        // when & then
        mockMvc.perform(delete(MOVIES_API_URL + "/{id}", nonExistentId))
                .andExpect(status().isNotFound());
    }

    @Test
    void getMoviesTest_tooLargePageSizeShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(MOVIES_API_URL).param("size", "1000"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMoviesTest_shouldFilterByProviderName() throws Exception {
        movieJpaRepository.save(createMovie(5L, "Diuna", "Dune", LocalDate.of(2021, 9, 15), "Released",
                "/dune.jpg", Set.of("Sci-Fi"), Set.of(8L, 1899L)));
        movieJpaRepository.save(createMovie(6L, "Netflix i ja", "Netflix and Me", LocalDate.of(2022, 1, 1), "Released",
                "/me.jpg", Set.of("Komedia"), Set.of(1899L)));

        mockMvc.perform(get(MOVIES_API_URL).param("provider", "8"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[*].title", containsInAnyOrder("Diuna", "Paranormalna misja", "Wiedźmin")));
    }

    @Test
    void getMoviesTest_shouldListUpcomingSoonestFirstAndReleasedNewestFirst() throws Exception {
        LocalDate today = LocalDate.now();
        movieJpaRepository.save(createMovie(7L, "Diuna: Część trzecia", "Dune: Part Three", today.plusDays(300),
                "Post Production", null, Set.of(), Set.of()));
        movieJpaRepository.save(createMovie(8L, "Avengers: Doomsday", "Avengers: Doomsday", today.plusDays(20),
                "Post Production", null, Set.of(), Set.of()));
        movieJpaRepository.save(createMovie(9L, "Bez tytułu", "Untitled", null, "Planned", null, Set.of(), Set.of()));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "UPCOMING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title",
                        contains("Avengers: Doomsday", "Diuna: Część trzecia", "Bez tytułu")));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "RELEASED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title",
                        contains("Jurassic World: Odrodzenie", "Bugonia", "Paranormalna misja", "Wiedźmin")));
    }

    @Test
    void getMoviesTest_shouldSortByTitleOfTheChosenLanguage() throws Exception {
        movieJpaRepository.save(createMovie(578L, "Szczęki", "Jaws", LocalDate.of(1975, 6, 20),
                "Released", null, Set.of(), Set.of()));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "RELEASED")
                        .param("sortBy", "TITLE").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Bugonia", "Jurassic World: Odrodzenie",
                        "Paranormalna misja", "Szczęki", "Wiedźmin")));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "RELEASED")
                        .param("sortBy", "TITLE").param("sortDirection", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Wiedźmin", "Szczęki", "Paranormalna misja",
                        "Jurassic World: Odrodzenie", "Bugonia")));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "RELEASED").param("language", "ORIGINAL")
                        .param("sortBy", "TITLE").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Bugonia", "Szczęki", "Jurassic World: Odrodzenie",
                        "Paranormalna misja", "Wiedźmin")));
    }

    @Test
    void getMoviesTest_shouldSortByReleaseDateOrDateAdded() throws Exception {
        MovieEntity addedLater = createMovie(578L, "Szczęki", "Jaws", LocalDate.of(1975, 6, 20),
                "Released", null, Set.of(), Set.of());
        addedLater.setCreatedAt(MOCK_DATE.plusDays(1));
        movieJpaRepository.save(addedLater);

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "RELEASED")
                        .param("sortBy", "RELEASE_DATE").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Szczęki", "Wiedźmin", "Paranormalna misja",
                        "Bugonia", "Jurassic World: Odrodzenie")));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "RELEASED")
                        .param("sortBy", "CREATED_AT").param("sortDirection", "DESC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Szczęki"));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "RELEASED")
                        .param("sortBy", "CREATED_AT").param("sortDirection", "ASC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[4].title").value("Szczęki"));
    }

    @Test
    void getMoviesTest_invalidSortShouldReturnBadRequest() throws Exception {
        mockMvc.perform(get(MOVIES_API_URL).param("sortBy", "UPDATED_AT"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMoviesTest_shouldUseTheDigitalReleaseOfTheChosenLanguage() throws Exception {
        LocalDate today = LocalDate.now();
        MovieEntity digitalLaterInPoland = createMovie(10L, "Konklawe", "Conclave", today.minusDays(60),
                "Released", null, Set.of(), Set.of());
        digitalLaterInPoland.setDigitalReleaseDate(today.minusDays(10));
        digitalLaterInPoland.setDigitalReleaseDatePl(today.plusDays(30));
        MovieEntity cinemaLaterInPoland = createMovie(11L, "Nowość", "Novelty", today.minusDays(5),
                "Released", null, Set.of(), Set.of());
        cinemaLaterInPoland.setReleaseDatePl(today.plusDays(10));
        movieJpaRepository.saveAll(List.of(digitalLaterInPoland, cinemaLaterInPoland));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "UPCOMING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Nowość", "Konklawe")))
                .andExpect(jsonPath("$.content[0].availableDate").value(today.plusDays(10).toString()))
                .andExpect(jsonPath("$.content[1].availableDate").value(today.plusDays(30).toString()));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "UPCOMING").param("language", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get(MOVIES_API_URL).param("availability", "RELEASED").param("language", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Nowość"))
                .andExpect(jsonPath("$.content[0].availableDate").value(today.minusDays(5).toString()))
                .andExpect(jsonPath("$.content[1].title").value("Konklawe"))
                .andExpect(jsonPath("$.content[1].availableDate").value(today.minusDays(10).toString()));
    }

    @Test
    void getMovieProvidersTest_shouldCountMoviesPerProviderName() throws Exception {
        movieJpaRepository.save(createMovie(5L, "Diuna", "Dune", LocalDate.of(2021, 9, 15), "Released",
                "/dune.jpg", Set.of("Sci-Fi"), Set.of(8L, 1899L)));

        mockMvc.perform(get(MOVIES_API_URL + "/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("HBO Max", "Netflix", "Amazon Prime Video", "Disney Plus")))
                .andExpect(jsonPath("$[1].id").value(8))
                .andExpect(jsonPath("$[1].count").value(3))
                .andExpect(jsonPath("$[1].logoPath").isString())
                .andExpect(jsonPath("$[3].count").value(1));
    }

    @Test
    void getMoviesTest_shouldFilterByGenreId() throws Exception {
        mockMvc.perform(get(MOVIES_API_URL).param("genre", "27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].title", containsInAnyOrder("Wiedźmin", "Paranormalna misja")));

        mockMvc.perform(get(MOVIES_API_URL).param("genre", "27").param("provider", "119"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Paranormalna misja"));
    }

    @Test
    void getMovieGenresTest_shouldCountMoviesPerGenreForTheGivenProvider() throws Exception {
        mockMvc.perform(get(MOVIES_API_URL + "/genres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].id").value(27))
                .andExpect(jsonPath("$[0].name").value("Horror"))
                .andExpect(jsonPath("$[0].count").value(2));

        mockMvc.perform(get(MOVIES_API_URL + "/genres").param("provider", "1899"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Fantasy", "Horror", "Sci-Fi", "Tajemnica")));
    }

    @Test
    void getMovieGenresTest_shouldNameGenresInEnglishInOriginalLanguage() throws Exception {
        mockMvc.perform(get(MOVIES_API_URL + "/genres").param("language", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", containsInAnyOrder(
                        "Horror", "Fantasy", "Thriller", "Science Fiction", "Mystery", "Action")));

        mockMvc.perform(get(MOVIES_API_URL).param("search", "mystery").param("language", "ORIGINAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Bugonia")))
                .andExpect(jsonPath("$.content[0].genres", containsInAnyOrder("Science Fiction", "Mystery")));
    }

    @Test
    void getMoviesTest_shouldFilterByAnyOfTheSubscribedServices() throws Exception {
        subscribeOnly(vodProviderSubscriptionJpaRepository, 119L, 337L);

        mockMvc.perform(get(MOVIES_API_URL).param("subscribed", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].title", containsInAnyOrder("Paranormalna misja", "Bugonia")));

        mockMvc.perform(get(MOVIES_API_URL).param("subscribed", "true").param("genre", "27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Paranormalna misja"));
    }

    @Test
    void getMovieGenresTest_shouldCountOnlyMoviesOnTheSubscribedServices() throws Exception {
        subscribeOnly(vodProviderSubscriptionJpaRepository, 119L);

        mockMvc.perform(get(MOVIES_API_URL + "/genres").param("subscribed", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Horror", "Thriller")))
                .andExpect(jsonPath("$[0].count").value(1));
    }

    @Test
    void getMovieProvidersTest_shouldCountOnlyMoviesOfTheGivenGenre() throws Exception {
        mockMvc.perform(get(MOVIES_API_URL + "/providers").param("genre", "27"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Netflix", "Amazon Prime Video", "HBO Max")))
                .andExpect(jsonPath("$[0].count").value(2));
    }

    @Test
    void saveMovieTest_shouldLinkGenresByTmdbIdAndAddUnknownOnes() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo(SAVE_DETAILS))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 5002, "title": "Nowy film", "original_title": "New Movie",
                                 "genres": [{"id": 18, "name": "Drama"}, {"id": 99999, "name": "Nowy gatunek"}]}
                                """)));

        mockMvc.perform(post(MOVIES_API_URL + "/{tmdbId}", 5002L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.genres", containsInAnyOrder("Dramat", "Nowy gatunek")));

        assertEquals("Dramat", genreJpaRepository.findById(18L).orElseThrow().getName());
        assertEquals("Nowy gatunek", genreJpaRepository.findById(99999L).orElseThrow().getName());
    }

    @Test
    void saveMovieTest_shouldAddAnUnknownProviderToTheDictionary() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo(SAVE_DETAILS))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id": 5003, "title": "Nowy serwis", "original_title": "New Service",
                                 "watch/providers": {"results": {"PL": {"flatrate": [
                                   {"provider_id": 99998, "provider_name": "Nowy VOD", "logo_path": "/nowy.png"}]}}}}
                                """)));

        mockMvc.perform(post(MOVIES_API_URL + "/{tmdbId}", 5003L))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.vodProviders[0].id").value(99998))
                .andExpect(jsonPath("$.vodProviders[0].name").value("Nowy VOD"));

        assertEquals("/nowy.png", vodProviderJpaRepository.findById(99998L).orElseThrow().getLogoPath());
    }

    @Test
    void syncSingleMovieTest_shouldRefreshGenres() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .withQueryParam("append_to_response", equalTo(SAVE_DETAILS))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_get_movie_save_response.json")));
        Long movieId = findByTitle("Jurassic World: Odrodzenie").orElseThrow().getId();

        mockMvc.perform(patch("/api/sync/movies/{movieId}", movieId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fieldChanges[?(@.fieldName == 'Genres')].oldValue").value("[Akcja]"))
                .andExpect(jsonPath("$.fieldChanges[?(@.fieldName == 'Genres')].newValue")
                        .value("[Animacja, Familijny, Fantasy, Komedia, Przygodowy]"));

        mockMvc.perform(get(MOVIES_API_URL).param("genre", "16"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(movieId));
    }

    @Test
    void searchMoviesTest_shouldMarkMoviesAlreadyOnTheWatchlist() throws Exception {
        Long id = movieJpaRepository.save(createMovie(701387L, "Bugonia", "Bugonia", LocalDate.of(2025, 10, 23),
                "Released", "/bugonia.jpg", Set.of(), Set.of())).getId();
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/search/movie"))
                .withQueryParam("query", equalTo("bugonia"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_search_movies_response.json")));

        mockMvc.perform(get(MOVIES_API_URL + "/search").param("query", "bugonia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].libraryId").value(id))
                .andExpect(jsonPath("$[0].originalTitle").value("Bugonia"));
    }

    @Test
    void searchMoviesTest_shouldMarkAMovieAddedAfterTheSameSearch() throws Exception {
        wireMockServer.stubFor(WireMock.get(urlPathEqualTo("/search/movie"))
                .withQueryParam("query", equalTo("saved"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"page": 1, "results": [{"id": 808, "title": "Shrek", "original_title": "Shrek",
                                "poster_path": null, "release_date": "2020-01-01"}]}""")));
        wireMockServer.stubFor(WireMock.get(urlPathMatching("/movie/\\d+"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBodyFile("wiremock/tmdb_get_movie_save_response.json")));

        mockMvc.perform(get(MOVIES_API_URL + "/search").param("query", "saved"))
                .andExpect(jsonPath("$[0].libraryId").isEmpty());
        mockMvc.perform(post(MOVIES_API_URL + "/{tmdbId}", 808L))
                .andExpect(status().isCreated());

        mockMvc.perform(get(MOVIES_API_URL + "/search").param("query", "saved"))
                .andExpect(jsonPath("$[0].libraryId").isNumber());
    }

    // -- HELPERS --

    private MovieEntity createMovie(Long tmdbId, String title, String originalTitle,
                                    LocalDate releaseDate, String status, String poster,
                                    Set<String> genres, Set<Long> providerIds) {
        MovieEntity movieEntity = new MovieEntity();
        movieEntity.setTmdbId(tmdbId);
        movieEntity.setTitle(title);
        movieEntity.setOriginalTitle(originalTitle);
        movieEntity.setReleaseDate(releaseDate);
        movieEntity.setStatus(status);
        movieEntity.setPoster(poster);
        movieEntity.setGenres(genreJpaRepository.findAll().stream()
                .filter(genre -> genres.contains(genre.getName()))
                .collect(Collectors.toSet()));
        movieEntity.setVodProviders(new HashSet<>(vodProviderJpaRepository.findAllById(providerIds)));
        movieEntity.setCreatedAt(MOCK_DATE);
        return movieEntity;
    }

    private Optional<MovieEntity> findByTitle(String title) {
        return movieJpaRepository.findAll().stream()
                .filter(g -> g.getTitle().equals(title))
                .findFirst();
    }

}