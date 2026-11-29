package com.matkon.gamelog.api.movie;

import com.matkon.gamelog.api.common.VodProviderCountResponse;
import com.matkon.gamelog.api.common.VodProviderResponse;
import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.common.model.VodProviderCount;
import com.matkon.gamelog.domain.movie.model.Genre;
import com.matkon.gamelog.domain.movie.model.GenreCount;
import com.matkon.gamelog.domain.movie.model.Movie;
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MovieApiMapper {

    @Mapping(target = "availableDate", expression = "java(movie.availableDate(language))")
    MovieListResponse mapMovieToMovieListResponse(Movie movie, @Context ContentLanguage language);

    MovieResponse mapMovieToMovieResponse(Movie movie, @Context ContentLanguage language);

    @Mapping(target = "libraryId", source = "id")
    MovieSearchResponse mapMovieToMovieSearchResponse(Movie movie);

    VodProviderResponse mapVodProviderToVodProviderResponse(VodProvider provider);

    VodProviderCountResponse mapVodProviderCountToVodProviderCountResponse(VodProviderCount count);

    default MovieGenreResponse mapGenreCountToMovieGenreResponse(GenreCount genreCount, @Context ContentLanguage language) {
        return new MovieGenreResponse(genreCount.genre().id(), genreCount.genre().name(language), genreCount.count());
    }

    default String mapGenreToName(Genre genre, @Context ContentLanguage language) {
        return genre.name(language);
    }
}
