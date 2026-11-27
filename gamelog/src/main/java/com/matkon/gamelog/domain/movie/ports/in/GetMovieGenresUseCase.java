package com.matkon.gamelog.domain.movie.ports.in;

import com.matkon.gamelog.domain.movie.model.GenreCount;

import java.util.List;

public interface GetMovieGenresUseCase {
    List<GenreCount> getGenres(Long provider, boolean subscribed);
}
