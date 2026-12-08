package com.matkon.gamelog.api;

import com.matkon.gamelog.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class OpenApiContractTest {

    private static final String SCHEMAS = "$.components.schemas.";

    @Autowired
    MockMvc mockMvc;

    @Test
    void gameResponsesRequireEveryPropertyAndMarkOnlyEmptyableOnesNullable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(SCHEMAS + "GameResponse.required", containsInAnyOrder(
                        "id", "status", "rating", "notes", "platform", "favorite", "createdAt", "updatedAt",
                        "completedAt", "igdbId", "title", "releaseDate", "imageUrl", "playTime")))
                .andExpect(jsonPath(SCHEMAS + "GameResponse.properties.title.nullable").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "GameResponse.properties.status.nullable").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "GameResponse.properties.rating.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "GameResponse.properties.imageUrl.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "GameDetailsResponse.required", containsInAnyOrder("game", "details")))
                .andExpect(jsonPath(SCHEMAS + "GameDetailsResponse.properties.details.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "PageResponseGameResponse.required",
                        hasItems("content", "page", "size", "totalElements", "totalPages")))
                .andExpect(jsonPath(SCHEMAS + "GameStats.required", hasItems("totalGames", "wishlisted")))
                .andExpect(jsonPath(SCHEMAS + "FieldChange.properties.oldValue.nullable").value(true));
    }

    @Test
    void tvShowResponsesRequireEveryPropertyAndMarkOnlyEmptyableOnesNullable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(SCHEMAS + "TVShowResponse.required", hasItems(
                        "id", "name", "originalName", "trackingType", "seasons", "posterPath", "ratingOverall", "nextEpisode")))
                .andExpect(jsonPath(SCHEMAS + "TVShowResponse.properties.name.nullable").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "TVShowResponse.properties.originalName.nullable").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "TVShowResponse.properties.posterPath.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "TVShowResponse.properties.ratingOverall.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "TVShowResponse.properties.nextEpisode.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "TVShowListResponse.required", hasItems("name", "originalName", "percentageProgress")))
                .andExpect(jsonPath(SCHEMAS + "TVShowSearchResponse.required", hasItems("name", "originalName")))
                .andExpect(jsonPath(SCHEMAS + "SeasonResponse.required", hasItems("id", "episodeCount", "rating")))
                .andExpect(jsonPath(SCHEMAS + "SeasonResponse.properties.airDate.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "SeasonResponse.properties.rating.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "TVShowStatsResponse.required", hasItems("total", "watching")))
                .andExpect(jsonPath(SCHEMAS + "EpisodeResponse.required", containsInAnyOrder("episodeNumber", "name",
                        "overview", "airDate", "runtime", "stillPath", "voteAverage", "episodeType")))
                .andExpect(jsonPath(SCHEMAS + "EpisodeResponse.properties.name.nullable").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "EpisodeResponse.properties.airDate.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "EpisodeResponse.properties.stillPath.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "TVShowDetailsResponse.required",
                        containsInAnyOrder("overview", "trailerKey", "backdrops")))
                .andExpect(jsonPath(SCHEMAS + "TVShowDetailsResponse.properties.overview.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "TVShowDetailsResponse.properties.trailerKey.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "TVShowDetailsResponse.properties.backdrops.nullable").doesNotExist());
    }

    @Test
    void movieResponsesRequireEveryPropertyAndMarkOnlyEmptyableOnesNullable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(SCHEMAS + "MovieListResponse.required", hasItems(
                        "id", "title", "originalTitle", "releaseDate", "availableDate", "poster", "genres", "vodProviders")))
                .andExpect(jsonPath(SCHEMAS + "MovieListResponse.properties.availableDate.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "MovieListResponse.properties.title.nullable").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "MovieListResponse.properties.poster.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "MovieResponse.required", hasItems(
                        "overview", "runtime", "releaseDatePl", "digitalReleaseDate", "digitalReleaseDatePl", "createdAt", "tmdbId")))
                .andExpect(jsonPath(SCHEMAS + "MovieResponse.properties.digitalReleaseDatePl.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "MovieResponse.properties.overview.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "MovieResponse.required", hasItems("trailerKey", "backdrops")))
                .andExpect(jsonPath(SCHEMAS + "MovieResponse.properties.trailerKey.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "MovieResponse.properties.backdrops.nullable").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "MovieResponse.properties.runtime.nullable").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "MovieSearchResponse.required", hasItems("tmdbId", "title", "libraryId")))
                .andExpect(jsonPath(SCHEMAS + "MovieSearchResponse.properties.libraryId.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "VodProviderResponse.required",
                        containsInAnyOrder("id", "name", "logoPath")))
                .andExpect(jsonPath(SCHEMAS + "VodProviderResponse.properties.logoPath.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "VodProviderCountResponse.required",
                        containsInAnyOrder("id", "name", "logoPath", "count")))
                .andExpect(jsonPath(SCHEMAS + "MovieGenreResponse.required", containsInAnyOrder("id", "name", "count")));
    }

    @Test
    void vodProviderSubscriptionResponseRequiresEveryPropertyAndMarksOnlyTheLogoNullable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(SCHEMAS + "VodProviderSubscriptionResponse.required",
                        containsInAnyOrder("id", "name", "logoPath", "subscribed")))
                .andExpect(jsonPath(SCHEMAS + "VodProviderSubscriptionResponse.properties.logoPath.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "VodProviderSubscriptionResponse.properties.subscribed.nullable").doesNotExist());
    }

    @Test
    void authContractRequiresEveryProperty() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(SCHEMAS + "CurrentUserResponse.required", containsInAnyOrder("id", "username", "role")))
                .andExpect(jsonPath(SCHEMAS + "LoginRequest.required", containsInAnyOrder("username", "password")));
    }

    @Test
    void gameUpdateRequestKeepsPropertiesOptionalAndClearableOnesNullable() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(SCHEMAS + "GameUpdateRequest.required").doesNotExist())
                .andExpect(jsonPath(SCHEMAS + "GameUpdateRequest.properties.rating.nullable").value(true))
                .andExpect(jsonPath(SCHEMAS + "GameUpdateRequest.properties.status.nullable").doesNotExist());
    }
}
