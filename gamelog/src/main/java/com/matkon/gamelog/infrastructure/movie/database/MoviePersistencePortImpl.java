package com.matkon.gamelog.infrastructure.movie.database;

import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.ports.out.MoviePersistencePort;
import com.matkon.gamelog.infrastructure.common.PageResults;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
@AllArgsConstructor
public class MoviePersistencePortImpl implements MoviePersistencePort {

    private final MovieJpaRepository movieJpaRepository;
    private final MovieMapper movieMapper;

    @Override
    public PageResult<Movie> findMovies(int page, int size, String search) {
        return PageResults.from(
                movieJpaRepository.findMovies(PageRequest.of(page, size), search),
                movieMapper::mapMovieEntityToMovie);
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
