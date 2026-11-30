package com.matkon.gamelog.domain.movie.ports.in;

import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.model.MovieAvailability;
import com.matkon.gamelog.domain.movie.model.MovieSort;

public interface GetMoviesUseCase {
    PageResult<Movie> getMovies(int page, int size, String search, Long provider, boolean subscribed, Long genre, MovieAvailability availability,
                                ContentLanguage language, MovieSort sortBy, SortDirection sortDirection);
}
