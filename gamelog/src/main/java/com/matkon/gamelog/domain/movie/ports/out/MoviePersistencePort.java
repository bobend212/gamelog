package com.matkon.gamelog.domain.movie.ports.out;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.movie.model.GenreCount;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.model.MovieAvailability;
import com.matkon.gamelog.domain.movie.model.MovieSort;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MoviePersistencePort {

    PageResult<Movie> findMovies(int page, int size, String search, Long provider, boolean subscribed, Long genre, MovieAvailability availability,
                                 ContentLanguage language, MovieSort sortBy, SortDirection sortDirection);

    List<Movie> findByTmdbIds(Collection<Long> tmdbIds);

    List<VodProviderCount> countMoviesPerProvider(Long genre);

    List<GenreCount> countMoviesPerGenre(Long provider, boolean subscribed);

    Optional<Movie> findById(Long id);

    List<Movie> findAll();

    boolean existsById(Long id);

    boolean existsByTmdbId(Long tmdbId);

    Movie save(Movie movie);

    void deleteById(Long id);
}
