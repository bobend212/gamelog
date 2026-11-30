package com.matkon.gamelog.infrastructure.movie.database;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.movie.model.Genre;
import com.matkon.gamelog.domain.movie.model.GenreCount;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.model.MovieAvailability;
import com.matkon.gamelog.domain.movie.model.MovieSort;
import com.matkon.gamelog.domain.movie.ports.out.MoviePersistencePort;
import com.matkon.gamelog.infrastructure.common.PageResults;
import com.matkon.gamelog.infrastructure.common.database.VodProviderResolver;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class MoviePersistencePortImpl implements MoviePersistencePort {

    private final MovieJpaRepository movieJpaRepository;
    private final GenreJpaRepository genreJpaRepository;
    private final VodProviderResolver vodProviderResolver;
    private final MovieMapper movieMapper;

    @Override
    public PageResult<Movie> findMovies(int page, int size, String search, Long provider, boolean subscribed, Long genre,
                                    MovieAvailability availability, ContentLanguage language, MovieSort sortBy,
                                    SortDirection sortDirection) {
        return PageResults.from(
                movieJpaRepository.findMovies(PageRequest.of(page, size), search, provider, subscribed, genre,
                        availability.name(), language.name(), LocalDate.now(), sortBy.name(), sortDirection.name()),
                movieMapper::mapMovieEntityToMovie);
    }

    @Override
    public List<Movie> findByTmdbIds(Collection<Long> tmdbIds) {
        return movieJpaRepository.findByTmdbIdIn(tmdbIds).stream()
                .map(movieMapper::mapMovieEntityToMovie)
                .toList();
    }

    @Override
    public List<VodProviderCount> countMoviesPerProvider(Long genre) {
        return movieJpaRepository.countMoviesPerProvider(genre).stream()
                .map(row -> new VodProviderCount((Long) row[0], (String) row[1], (String) row[2], (Long) row[3]))
                .toList();
    }

    @Override
    public List<GenreCount> countMoviesPerGenre(Long provider, boolean subscribed) {
        return movieJpaRepository.countMoviesPerGenre(provider, subscribed).stream()
                .map(row -> new GenreCount(new Genre((Long) row[0], (String) row[1], (String) row[2]), (Long) row[3]))
                .toList();
    }

    @Override
    public Optional<Movie> findById(Long id) {
        return movieJpaRepository.findById(id).map(movieMapper::mapMovieEntityToMovie);
    }

    @Override
    public List<Movie> findAll() {
        return movieJpaRepository.findAll().stream()
                .map(movieMapper::mapMovieEntityToMovie)
                .toList();
    }

    @Override
    public boolean existsById(Long id) {
        return movieJpaRepository.existsById(id);
    }

    @Override
    public boolean existsByTmdbId(Long tmdbId) {
        return movieJpaRepository.existsByTmdbId(tmdbId);
    }

    @Override
    @Transactional
    public Movie save(Movie movie) {
        MovieEntity movieEntity = movieMapper.mapMovieToMovieEntity(movie);
        movieEntity.setGenres(managedGenres(movie.getGenres()));
        movieEntity.setVodProviders(vodProviderResolver.resolve(movie.getVodProviders()));
        return movieMapper.mapMovieEntityToMovie(movieJpaRepository.save(movieEntity));
    }

    private Set<GenreEntity> managedGenres(Set<Genre> genres) {
        if (genres == null) {
            return new HashSet<>();
        }
        Map<Long, GenreEntity> known = genreJpaRepository.findAllById(genres.stream().map(Genre::id).toList()).stream()
                .collect(Collectors.toMap(GenreEntity::getId, Function.identity()));
        Set<GenreEntity> managed = new HashSet<>();
        genres.forEach(genre -> managed.add(Optional.ofNullable(known.get(genre.id()))
                .orElseGet(() -> genreJpaRepository.save(new GenreEntity(genre.id(), genre.name(), genre.nameEn())))));
        return managed;
    }

    @Override
    public void deleteById(Long id) {
        movieJpaRepository.deleteById(id);
    }
}
