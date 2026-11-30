package com.matkon.gamelog.domain.movie.ports.in;

import com.matkon.gamelog.domain.common.model.VodProviderCount;

import java.util.List;

public interface GetMovieProvidersUseCase {
    List<VodProviderCount> getProviders(Long genre);
}
