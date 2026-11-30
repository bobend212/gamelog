package com.matkon.gamelog.domain.movie.service;

import com.matkon.gamelog.common.exception.ItemAlreadyExistsException;
import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.common.sync.FieldDifference;
import com.matkon.gamelog.domain.common.sync.FieldSync;
import com.matkon.gamelog.domain.common.sync.SyncResult;
import com.matkon.gamelog.domain.common.sync.VodProvidersSync;
import com.matkon.gamelog.domain.movie.model.Genre;
import com.matkon.gamelog.domain.movie.model.GenreCount;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.model.MovieAvailability;
import com.matkon.gamelog.domain.movie.model.MovieSort;
import com.matkon.gamelog.domain.movie.ports.in.DeleteMovieUseCase;
import com.matkon.gamelog.domain.movie.ports.in.GetMovieGenresUseCase;
import com.matkon.gamelog.domain.movie.ports.in.GetMovieProvidersUseCase;
import com.matkon.gamelog.domain.movie.ports.in.GetMoviesUseCase;
import com.matkon.gamelog.domain.movie.ports.in.GetSingleMovieUseCase;
import com.matkon.gamelog.domain.movie.ports.in.SaveMovieUseCase;
import com.matkon.gamelog.domain.movie.ports.in.SearchMoviesUseCase;
import com.matkon.gamelog.domain.movie.ports.in.SyncAllMoviesUseCase;
import com.matkon.gamelog.domain.movie.ports.in.SyncSingleMovieUseCase;
import com.matkon.gamelog.domain.movie.ports.out.MovieInfoPort;
import com.matkon.gamelog.domain.movie.ports.out.MoviePersistencePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

@Slf4j
@Service
@RequiredArgsConstructor
public class MovieService implements GetMoviesUseCase, GetSingleMovieUseCase,
        SearchMoviesUseCase, DeleteMovieUseCase, SaveMovieUseCase, SyncSingleMovieUseCase, SyncAllMoviesUseCase,
        GetMovieProvidersUseCase, GetMovieGenresUseCase {

    private static final FieldSync<Movie, Set<VodProvider>> VOD_PROVIDERS_FIELD =
            VodProvidersSync.field(Movie::getVodProviders, Movie::setVodProviders);

    private static final List<FieldSync<Movie, ?>> RELEASE_DATE_FIELDS = List.of(
            new FieldSync<Movie, LocalDate>("Release Date", Movie::getReleaseDate, Movie::setReleaseDate, String::valueOf),
            new FieldSync<Movie, LocalDate>("Release Date PL", Movie::getReleaseDatePl, Movie::setReleaseDatePl, String::valueOf),
            new FieldSync<Movie, LocalDate>("Digital Release Date", Movie::getDigitalReleaseDate, Movie::setDigitalReleaseDate, String::valueOf),
            new FieldSync<Movie, LocalDate>("Digital Release Date PL", Movie::getDigitalReleaseDatePl, Movie::setDigitalReleaseDatePl, String::valueOf)
    );

    private static final List<FieldSync<Movie, ?>> ALL_MOVIES_SYNCED_FIELDS = Stream.concat(
            RELEASE_DATE_FIELDS.stream(), Stream.of(VOD_PROVIDERS_FIELD)).toList();

    private static final List<FieldSync<Movie, ?>> SINGLE_MOVIE_SYNCED_FIELDS = Stream.concat(Stream.of(
            new FieldSync<Movie, String>("Title", Movie::getTitle, Movie::setTitle, Function.identity()),
            new FieldSync<Movie, String>("Original Title", Movie::getOriginalTitle, Movie::setOriginalTitle, Function.identity()),
            new FieldSync<Movie, String>("Status", Movie::getStatus, Movie::setStatus, Function.identity()),
            new FieldSync<Movie, String>("Poster", Movie::getPoster, Movie::setPoster, Function.identity()),
            new FieldSync<Movie, Set<Genre>>("Genres", Movie::getGenres, Movie::setGenres,
                    genres -> genres.stream().map(Genre::name).sorted().toList().toString(),
                    genres -> genres.stream().map(Genre::id).collect(Collectors.toSet()))
    ), ALL_MOVIES_SYNCED_FIELDS.stream()).toList();

    private final MoviePersistencePort moviePersistencePort;
    private final MovieInfoPort movieInfoPort;

    @Override
    public PageResult<Movie> getMovies(int page, int size, String search, Long provider, boolean subscribed, Long genre,
                                     MovieAvailability availability, ContentLanguage language, MovieSort sortBy,
                                     SortDirection sortDirection) {
        return moviePersistencePort.findMovies(page, size, search, provider, subscribed, genre, availability, language,
                sortBy, sortDirection);
    }

    @Override
    public List<VodProviderCount> getProviders(Long genre) {
        return moviePersistencePort.countMoviesPerProvider(genre);
    }

    @Override
    public List<GenreCount> getGenres(Long provider, boolean subscribed) {
        return moviePersistencePort.countMoviesPerGenre(provider, subscribed);
    }

    @Override
    @Cacheable(value = "single_movie", key = "#id + '-' + #language")
    public Movie getSingleMovie(Long id, ContentLanguage language) {
        Movie movie = findExistingMovie(id);
        return movieInfoPort.getSingleMovieDetails(movie, language);
    }

    @Override
    @Cacheable(value = "movies_search_results", key = "#query")
    public List<Movie> searchMovies(String query) {
        List<Movie> results = movieInfoPort.searchMovies(query);
        Map<Long, Long> ownedIds = moviePersistencePort.findByTmdbIds(results.stream().map(Movie::getTmdbId).toList()).stream()
                .collect(Collectors.toMap(Movie::getTmdbId, Movie::getId, (first, second) -> first));
        results.forEach(result -> result.setId(ownedIds.get(result.getTmdbId())));
        return results;
    }

    @Override
    @CacheEvict(value = {"single_movie", "movies_search_results"}, allEntries = true)
    public void deleteMovie(Long movieId) {
        if (!moviePersistencePort.existsById(movieId)) {
            throw new ItemNotFoundException("Movie with ID '%s' not found in the database".formatted(movieId));
        }
        moviePersistencePort.deleteById(movieId);
    }

    @Override
    @CacheEvict(value = {"single_movie", "movies_search_results"}, allEntries = true)
    public Movie saveMovie(Long tmdbId) {
        if (moviePersistencePort.existsByTmdbId(tmdbId)) {
            throw new ItemAlreadyExistsException(tmdbId);
        }

        Movie movie = Optional.ofNullable(movieInfoPort.getSaveMovieDetails(tmdbId))
                .orElseThrow(() -> new ItemNotFoundException(
                        "Movie with ID '%s' not found in external API".formatted(tmdbId)));

        return moviePersistencePort.save(movie);
    }

    @Override
    @CacheEvict(value = "single_movie", allEntries = true)
    public SyncResult syncSingleMovie(Long movieId) {
        Movie localMovie = findExistingMovie(movieId);
        Movie latestMovieData = movieInfoPort.getSaveMovieDetails(localMovie.getTmdbId());

        List<FieldDifference> changes = SINGLE_MOVIE_SYNCED_FIELDS.stream()
                .map(field -> field.sync(localMovie, latestMovieData, latestMovieData.getTitle()))
                .flatMap(Optional::stream)
                .toList();

        if (!changes.isEmpty()) {
            moviePersistencePort.save(localMovie);
        }
        return new SyncResult(1, changes.isEmpty() ? 0 : 1, changes);
    }

    @Override
    @CacheEvict(value = "single_movie", allEntries = true)
    public SyncResult syncAllMovies() {
        List<Movie> movies = moviePersistencePort.findAll();
        Map<Long, Movie> latestByTmdbId = movieInfoPort.getMoviesDetails(movies.stream().map(Movie::getTmdbId).toList());

        int updatedCount = 0;
        List<FieldDifference> changes = new ArrayList<>();
        for (Movie localMovie : movies) {
            Movie latestMovieData = latestByTmdbId.get(localMovie.getTmdbId());
            List<FieldDifference> movieChanges = ALL_MOVIES_SYNCED_FIELDS.stream()
                    .map(field -> field.sync(localMovie, latestMovieData, localMovie.getTitle()))
                    .flatMap(Optional::stream)
                    .toList();
            if (!movieChanges.isEmpty()) {
                log.info("Update movie: {}", localMovie.getTitle());
                moviePersistencePort.save(localMovie);
                changes.addAll(movieChanges);
                updatedCount++;
            }
        }

        return new SyncResult(movies.size(), updatedCount, changes);
    }

    private Movie findExistingMovie(Long movieId) {
        return moviePersistencePort.findById(movieId)
                .orElseThrow(() -> new ItemNotFoundException("Movie with ID '%s' not found in the database".formatted(movieId)));
    }
}
