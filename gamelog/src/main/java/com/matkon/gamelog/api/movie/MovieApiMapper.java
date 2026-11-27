package com.matkon.gamelog.api.movie;

import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.model.MovieProvider;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MovieApiMapper {

    MovieListResponse mapMovieToMovieListResponse(Movie movie);

    @Mapping(source = "releaseDatePL", target = "releaseDatePL")
    MovieResponse mapMovieToMovieResponse(Movie movie);

    @Mapping(target = "libraryId", source = "id")
    MovieSearchResponse mapMovieToMovieSearchResponse(Movie movie);

    MovieProviderResponse mapMovieProviderToMovieProviderResponse(MovieProvider provider);
}
