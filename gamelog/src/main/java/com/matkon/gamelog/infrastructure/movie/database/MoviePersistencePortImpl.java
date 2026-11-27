package com.matkon.gamelog.infrastructure.movie.database;

import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.model.MovieAvailability;
import com.matkon.gamelog.domain.movie.ports.out.MoviePersistencePort;
import com.matkon.gamelog.infrastructure.common.PageResults;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@AllArgsConstructor
public class MoviePersistencePortImpl implements MoviePersistencePort {

    private final MovieJpaRepository movieJpaRepository;
    private final MovieMapper movieMapper;

    @Override
    public PageResult<Movie> findMovies(int page, int size, String search, String provider, MovieAvailability availability) {
        return PageResults.from(
                movieJpaRepository.findMovies(PageRequest.of(page, size), search, provider, availability.name(), LocalDate.now()),
                movieMapper::mapMovieEntityToMovie);
    }

    @Override
    public List<Movie> findByTmdbIds(Collection<Long> tmdbIds) {
        return movieJpaRepository.findByTmdbIdIn(tmdbIds).stream()
                .map(movieMapper::mapMovieEntityToMovie)
                .toList();
    }

    @Override
    public Map<String, Long> countMoviesPerProvider() {
        return movieJpaRepository.countMoviesPerProvider().stream()
                .collect(Collectors.toMap(row -> (String) row[0], row -> (Long) row[1]));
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
    public Movie save(Movie movie) {
        return movieMapper.mapMovieEntityToMovie(movieJpaRepository.save(movieMapper.mapMovieToMovieEntity(movie)));
    }

    @Override
    public void deleteById(Long id) {
        movieJpaRepository.deleteById(id);
    }
}
