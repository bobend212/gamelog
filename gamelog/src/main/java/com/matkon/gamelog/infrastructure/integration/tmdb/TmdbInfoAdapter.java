package com.matkon.gamelog.infrastructure.integration.tmdb;

import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.domain.common.model.ContentLanguage;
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
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
class TmdbInfoAdapter implements MovieInfoPort, TVShowInfoPort {

    private static final String LANGUAGE_EN = "en-US";
    private static final String LANGUAGE_PL = "pl-PL";
    private static final String COUNTRY_PL = "PL";
    private static final String COUNTRY_US = "US";
    private static final int RELEASE_TYPE_THEATRICAL = 3;
    private static final int RELEASE_TYPE_DIGITAL = 4;
    private static final String POLISH_EPISODE_PLACEHOLDER = "Odcinek ";
    private static final String APPEND_TO_RESPONSE = "append_to_response";
    private static final String WATCH_PROVIDERS = "watch/providers";
    private static final String RELEASE_DATES = "release_dates";
    private static final String TRANSLATIONS = "translations";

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
    public Movie getSingleMovieDetails(Movie movie, ContentLanguage language) {
        TmdbMovieInfoDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/movie/" + movie.getTmdbId())
                        .queryParam(APPEND_TO_RESPONSE, TRANSLATIONS)
                        .build())
                .retrieve()
                .body(TmdbMovieInfoDto.class);

        if (response == null) {
            throw new ItemNotFoundException(
                    "Movie with following ID '%s' does not exist in the API".formatted(movie.getTmdbId()));
        }

        Movie movieDetails = tmdbMapper.mapTmdbMovieInfoDtoToMovie(movie, response);
        String englishOverview = translated(response.getTranslations(), LANGUAGE_EN, "overview");
        movieDetails.setOverview(language == ContentLanguage.PL
                ? firstNonNull(translated(response.getTranslations(), LANGUAGE_PL, "overview"), englishOverview)
                : englishOverview);
        return movieDetails;
    }

    @Override
    public Movie getSaveMovieDetails(Long tmdbId) {
        TmdbMovieSaveDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/movie/" + tmdbId)
                        .queryParam("language", LANGUAGE_PL)
                        .queryParam(APPEND_TO_RESPONSE, String.join(",", WATCH_PROVIDERS, RELEASE_DATES, TRANSLATIONS))
                        .build())
                .retrieve()
                .body(TmdbMovieSaveDto.class);

        if (response == null) {
            throw new ItemNotFoundException(
                    "Movie with following ID '%s' does not exist in the API".formatted(tmdbId));
        }

        Movie movie = tmdbMapper.mapTmdbMovieSaveDtoToMovie(response);
        movie.setTitle(firstNonNull(
                translated(response.getTranslations(), LANGUAGE_PL, "title"),
                translated(response.getTranslations(), LANGUAGE_EN, "title"),
                response.getOriginal_title()));
        movie.setReleaseDatePl(releaseDate(response.getReleaseDates(), COUNTRY_PL, RELEASE_TYPE_THEATRICAL));
        movie.setDigitalReleaseDate(releaseDate(response.getReleaseDates(), COUNTRY_US, RELEASE_TYPE_DIGITAL));
        movie.setDigitalReleaseDatePl(releaseDate(response.getReleaseDates(), COUNTRY_PL, RELEASE_TYPE_DIGITAL));
        movie.setVodProviders(extractVodProviders(response.getWatchProviders()));
        return movie;
    }

    @Override
    public Map<Long, Movie> getMoviesDetails(Collection<Long> tmdbIds) {
        return ParallelFetcher.fetchAll(tmdbIds, this::getSaveMovieDetails);
    }

    private static String translated(JsonNode translations, String language, String field) {
        if (translations == null) {
            return null;
        }

        for (JsonNode translation : translations.path("translations")) {
            String translationLanguage = translation.path("iso_639_1").asString() + "-" + translation.path("iso_3166_1").asString();
            if (language.equals(translationLanguage)) {
                String value = translation.path("data").path(field).asString("");
                return value.isBlank() ? null : value;
            }
        }
        return null;
    }

    @SafeVarargs
    private static <T> T firstNonNull(T... values) {
        return Stream.of(values).filter(Objects::nonNull).findFirst().orElse(null);
    }

    private static LocalDate releaseDate(JsonNode releaseDates, String country, int type) {
        if (releaseDates == null) {
            return null;
        }

        LocalDate earliest = null;
        for (JsonNode countryNode : releaseDates.path("results")) {
            if (!country.equals(countryNode.path("iso_3166_1").asString())) {
                continue;
            }
            for (JsonNode release : countryNode.path("release_dates")) {
                String date = release.path("release_date").asString(null);
                if (release.path("type").asInt(-1) != type || date == null) {
                    continue;
                }
                LocalDate releaseDate = OffsetDateTime.parse(date).toLocalDate();
                if (earliest == null || releaseDate.isBefore(earliest)) {
                    earliest = releaseDate;
                }
            }
        }
        return earliest;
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
                        .queryParam("language", LANGUAGE_PL)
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
                        .queryParam(APPEND_TO_RESPONSE, String.join(",", WATCH_PROVIDERS, TRANSLATIONS))
                        .build())
                .retrieve()
                .body(TmdbTVShowSaveDto.class);

        if (response == null) {
            throw new ItemNotFoundException(
                    "TV Show with following ID '%s' does not exist in the API".formatted(tmdbId));
        }

        TVShow tvShow = tmdbMapper.mapTmdbTVShowSaveDtoToTVShow(response);
        tvShow.setName(firstNonNull(translated(response.getTranslations(), LANGUAGE_PL, "name"), response.getName()));
        tvShow.setVodProviders(extractVodProviders(response.getWatchProviders()));
        return tvShow;
    }

    @Override
    public Map<Long, TVShow> getTVShowsDetails(Collection<Long> tmdbIds) {
        return ParallelFetcher.fetchAll(tmdbIds, this::getSaveTVShowDetails);
    }

    @Override
    public String getTVShowOverview(Long tmdbId, ContentLanguage language) {
        TmdbTVShowSaveDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/tv/" + tmdbId)
                        .queryParam(APPEND_TO_RESPONSE, TRANSLATIONS)
                        .build())
                .retrieve()
                .body(TmdbTVShowSaveDto.class);

        if (response == null) {
            throw new ItemNotFoundException(
                    "TV Show with following ID '%s' does not exist in the API".formatted(tmdbId));
        }

        String englishOverview = translated(response.getTranslations(), LANGUAGE_EN, "overview");
        return language == ContentLanguage.PL
                ? firstNonNull(translated(response.getTranslations(), LANGUAGE_PL, "overview"), englishOverview)
                : englishOverview;
    }

    @Override
    public List<Episode> getSeasonEpisodes(Long tmdbId, int seasonNumber, ContentLanguage language) {
        List<Episode> englishEpisodes = fetchSeasonEpisodes(tmdbId, seasonNumber, LANGUAGE_EN);
        if (language == ContentLanguage.ORIGINAL) {
            return englishEpisodes;
        }

        Map<Integer, Episode> englishByNumber = englishEpisodes.stream()
                .collect(Collectors.toMap(Episode::episodeNumber, Function.identity(), (first, second) -> first));
        return fetchSeasonEpisodes(tmdbId, seasonNumber, LANGUAGE_PL).stream()
                .map(episode -> withEnglishFallback(episode, englishByNumber.get(episode.episodeNumber())))
                .toList();
    }

    private List<Episode> fetchSeasonEpisodes(Long tmdbId, int seasonNumber, String language) {
        TmdbSeasonDetailsDto response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/tv/" + tmdbId + "/season/" + seasonNumber)
                        .queryParam("language", language)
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

    private static Episode withEnglishFallback(Episode polish, Episode english) {
        if (english == null) {
            return polish;
        }

        boolean untranslatedName = polish.name() == null || polish.name().isBlank()
                || polish.name().equals(POLISH_EPISODE_PLACEHOLDER + polish.episodeNumber());
        boolean untranslatedOverview = polish.overview() == null || polish.overview().isBlank();
        return new Episode(polish.episodeNumber(),
                untranslatedName ? english.name() : polish.name(),
                untranslatedOverview ? english.overview() : polish.overview(),
                polish.airDate(), polish.runtime(), polish.stillPath(), polish.voteAverage(), polish.episodeType());
    }
}
