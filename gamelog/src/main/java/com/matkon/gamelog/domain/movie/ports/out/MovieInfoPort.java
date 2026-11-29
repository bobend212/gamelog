package com.matkon.gamelog.domain.movie.ports.out;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.movie.model.Movie;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface MovieInfoPort {

    List<Movie> searchMovies(String query);

    Movie getSingleMovieDetails(Movie movie, ContentLanguage language);

    Movie getSaveMovieDetails(Long tmdbId);

    Map<Long, Movie> getMoviesDetails(Collection<Long> tmdbIds);
}
