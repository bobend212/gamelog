package com.matkon.gamelog.domain.movie.ports.out;

import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.movie.model.Movie;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface MovieInfoPort {

    List<Movie> searchMovies(String query);

    Movie getSingleMovieDetails(Movie movie);

    Movie getSaveMovieDetails(Long tmdbId);

    Map<Long, Set<VodProvider>> getMovieVodProviders(Collection<Long> tmdbIds);
}
