package com.matkon.gamelog.infrastructure.integration.tmdb;

import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.ports.out.MovieInfoPort;
import com.matkon.gamelog.domain.tvshow.model.Episode;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.domain.tvshow.ports.out.TVShowInfoPort;
import com.matkon.gamelog.infrastructure.integration.tmdb.dto.TmdbMovieInfoDto;
import com.matkon.gamelog.infrastructure.integration.tmdb.dto.TmdbMovieSaveDto;
import com.matkon.gamelog.infrastructure.integration.tmdb.dto.TmdbMovieSearchResponse;
import com.matkon.gamelog.infrastructure.integration.tmdb.dto.TmdbSeasonDetailsDto;
import com.matkon.gamelog.infrastructure.integration.tmdb.dto.TmdbTVShowSaveDto;
import com.matkon.gamelog.infrastructure.common.ParallelFetcher;
import com.matkon.gamelog.infrastructure.integration.tmdb.dto.TmdbTVShowSearchResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
class TmdbInfoAdapter implements MovieInfoPort, TVShowInfoPort {

    private static final String LANGUAGE_EN = "en-US";
    private static final String LANGUAGE_PL = "pl-PL";
    private static final String APPEND_TO_RESPONSE = "append_to_response";
    private static final String WATCH_PROVIDERS = "watch/providers";
    private static final String RELEASE_DATES = "release_dates";

    RestClient restClient;
    TmdbMapper tmdbMapper;

    public TmdbInfoAdapter(@Qualifier("tmdbRestClient") RestClient restClient, TmdbMapper tmdbMapper) {
        this.restClient = restClient;
        this.tmdbMapper = tmdbMapper;
    }

    @Override
    public List<Movie> searchMovies(String query) {
        TmdbMovieSearchResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search/movie")
                        .queryParam("query", query)
                        .queryParam("language", LANGUAGE_PL)
                        .build())
                .retrieve()
                .body(TmdbMovieSearchResponse.class);

        if (response == null || response.getResults() == null) {
            return List.of();
        }

        return response.getResults().stream()
                .map(tmdbMapper::mapTmdbMovieSearchInfoDtoToMovie)
                .toList();
    }

    @Override
    public Movie getSingleMovieDetails(Movie movie) {
        TmdbMovieInfoDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/movie/" + movie.getTmdbId())
                        .queryParam("language", LANGUAGE_PL)
                        .queryParam(APPEND_TO_RESPONSE, RELEASE_DATES)
                        .build())
                .retrieve()
                .body(TmdbMovieInfoDto.class);

        if (response == null) {
            throw new ItemNotFoundException(
                    "Movie with following ID '%s' does not exist in the API".formatted(movie.getTmdbId()));
        }

        Movie movieDetails = tmdbMapper.mapTmdbMovieInfoDtoToMovie(movie, response);
        movieDetails.setReleaseDatePL(extractReleaseDatePL(response.getReleaseDates()));
        return movieDetails;
    }

    @Override
    public Movie getSaveMovieDetails(Long tmdbId) {
        TmdbMovieSaveDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/movie/" + tmdbId)
                        .queryParam("language", LANGUAGE_PL)
                        .queryParam(APPEND_TO_RESPONSE, WATCH_PROVIDERS)
                        .build())
                .retrieve()
                .body(TmdbMovieSaveDto.class);

        if (response == null) {
            throw new ItemNotFoundException(
                    "Movie with following ID '%s' does not exist in the API".formatted(tmdbId));
        }

        Movie movie = tmdbMapper.mapTmdbMovieSaveDtoToMovie(response);
        movie.setVodProviders(extractVodProviders(response.getWatchProviders()));
        return movie;
    }

    @Override
    public Map<Long, Set<VodProvider>> getMovieVodProviders(Collection<Long> tmdbIds) {
        return ParallelFetcher.fetchAll(tmdbIds, this::fetchMovieVodProviders);
    }

    private Set<VodProvider> fetchMovieVodProviders(Long tmdbId) {
        JsonNode response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/movie/" + tmdbId + "/watch/providers")
                        .queryParam("language", LANGUAGE_PL)
                        .build())
                .retrieve()
                .body(JsonNode.class);

        return extractVodProviders(response);
    }

    private static LocalDate extractReleaseDatePL(JsonNode releaseDates) {
        if (releaseDates == null) {
            return null;
        }

        JsonNode results = releaseDates.path("results");
        if (results.isMissingNode() || !results.isArray()) {
            return null;
        }

        JsonNode plNode = null;
        for (JsonNode countryNode : results) {
            if ("PL".equals(countryNode.path("iso_3166_1").asString())) {
                plNode = countryNode;
                break;
            }
        }

        if (plNode == null) {
            return null;
        }

        JsonNode plReleaseDates = plNode.path("release_dates");
        JsonNode releaseDateNode = null;
        if (plReleaseDates.isArray()) {
            for (JsonNode rd : plReleaseDates) {
                if (rd.path("type").asInt(-1) == 3) {
                    releaseDateNode = rd;
                    break;
                }
            }
        }

        if (releaseDateNode == null) {
            return null;
        }

        String releaseDateStr = releaseDateNode.path("release_date").asString(null);
        if (releaseDateStr == null) {
            return null;
        }

        return OffsetDateTime.parse(releaseDateStr).toLocalDate();
    }

    private static Set<VodProvider> extractVodProviders(JsonNode watchProviders) {
        Set<VodProvider> providers = new HashSet<>();
        if (watchProviders == null) {
            return providers;
        }

        JsonNode providersForCountry = watchProviders.path("results").path("PL");
        if (providersForCountry.has("flatrate")) {
            JsonNode flatrateArray = providersForCountry.get("flatrate");
            if (flatrateArray.isArray()) {
                for (JsonNode provider : flatrateArray) {
                    long id = provider.path("provider_id").asLong(0);
                    String name = provider.path("provider_name").asString();
                    String logoPath = provider.path("logo_path").asString();
                    if (id > 0 && !name.isEmpty() && !logoPath.isEmpty()) {
                        providers.add(new VodProvider(id, name, logoPath));
                    }
                }
            }
        }

        return providers;
    }

    @Override
    public List<TVShow> searchTVShows(String query) {
        TmdbTVShowSearchResponse response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/search/tv")
                        .queryParam("query", query)
                        .queryParam("language", LANGUAGE_EN)
                        .build())
                .retrieve()
                .body(TmdbTVShowSearchResponse.class);

        if (response == null || response.getResults() == null) {
            return List.of();
        }

        return response.getResults().stream()
                .map(tmdbMapper::mapTmdbTVShowSearchInfoDtoToTVShow)
                .toList();
    }

    @Override
    public TVShow getSaveTVShowDetails(Long tmdbId) {
        TmdbTVShowSaveDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/tv/" + tmdbId)
                        .queryParam("language", LANGUAGE_EN)
                        .queryParam(APPEND_TO_RESPONSE, WATCH_PROVIDERS)
                        .build())
                .retrieve()
                .body(TmdbTVShowSaveDto.class);

        if (response == null) {
            throw new ItemNotFoundException(
                    "TV Show with following ID '%s' does not exist in the API".formatted(tmdbId));
        }

        TVShow tvShow = tmdbMapper.mapTmdbTVShowSaveDtoToTVShow(response);
        tvShow.setVodProviders(extractVodProviders(response.getWatchProviders()));
        return tvShow;
    }

    @Override
    public Map<Long, TVShow> getTVShowsDetails(Collection<Long> tmdbIds) {
        return ParallelFetcher.fetchAll(tmdbIds, this::getSaveTVShowDetails);
    }

    @Override
    public List<Episode> getSeasonEpisodes(Long tmdbId, int seasonNumber) {
        TmdbSeasonDetailsDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/tv/" + tmdbId + "/season/" + seasonNumber)
                        .queryParam("language", LANGUAGE_EN)
                        .build())
                .retrieve()
                .body(TmdbSeasonDetailsDto.class);

        if (response == null || response.getEpisodes() == null) {
            return List.of();
        }

        return response.getEpisodes().stream()
                .map(tmdbMapper::mapTmdbEpisodeDtoToEpisode)
                .toList();
    }
}
