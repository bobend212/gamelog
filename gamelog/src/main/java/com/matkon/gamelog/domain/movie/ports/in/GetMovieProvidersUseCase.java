package com.matkon.gamelog.domain.movie.ports.in;

import com.matkon.gamelog.domain.movie.model.MovieProvider;

import java.util.List;

public interface GetMovieProvidersUseCase {
    List<MovieProvider> getProviders();
}
