package com.matkon.gamelog.api.movie;

import com.matkon.gamelog.api.common.VodProviderCountResponse;
import com.matkon.gamelog.api.common.VodProviderResponse;
import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.movie.model.Genre;
import com.matkon.gamelog.domain.movie.model.GenreCount;
import com.matkon.gamelog.domain.movie.model.Movie;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MovieApiMapper {

    MovieListResponse mapMovieToMovieListResponse(Movie movie);

    @Mapping(source = "releaseDatePL", target = "releaseDatePL")
    MovieResponse mapMovieToMovieResponse(Movie movie);

    @Mapping(target = "libraryId", source = "id")
    MovieSearchResponse mapMovieToMovieSearchResponse(Movie movie);

    VodProviderResponse mapVodProviderToVodProviderResponse(VodProvider provider);

    VodProviderCountResponse mapVodProviderCountToVodProviderCountResponse(VodProviderCount count);

    MovieGenreResponse mapGenreCountToMovieGenreResponse(GenreCount genreCount);

    default String mapGenreToName(Genre genre) {
        return genre.name();
    }
}
