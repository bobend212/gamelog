package com.matkon.gamelog.domain.movie.ports.out;

import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.movie.model.Movie;

import java.util.List;
import java.util.Optional;

public interface MoviePersistencePort {

    PageResult<Movie> findMovies(int page, int size, String search);

    Optional<Movie> findById(Long id);

    List<Movie> findAll();

    boolean existsById(Long id);

    boolean existsByTmdbId(Long tmdbId);

    Movie save(Movie movie);

    void deleteById(Long id);
}
