package com.matkon.gamelog.domain.movie.ports.in;

import com.matkon.gamelog.domain.common.model.VodProvider;

import java.util.List;

public interface GetMovieProvidersUseCase {
    List<VodProvider> getProviders();
}
