package com.matkon.gamelog.domain.movie.ports.in;

import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.movie.model.Movie;

public interface GetMoviesUseCase {

    PageResult<Movie> getMovies(int page, int size, String search);
}
