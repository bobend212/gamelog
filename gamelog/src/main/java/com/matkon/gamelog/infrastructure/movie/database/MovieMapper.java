package com.matkon.gamelog.infrastructure.movie.database;

import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.movie.model.Genre;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.infrastructure.common.database.VodProviderEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MovieMapper {

    Movie mapMovieEntityToMovie(MovieEntity movieEntity);

    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "genres", ignore = true)
    @Mapping(target = "vodProviders", ignore = true)
    MovieEntity mapMovieToMovieEntity(Movie movie);

    Genre mapGenreEntityToGenre(GenreEntity genreEntity);

    VodProvider mapVodProviderEntityToVodProvider(VodProviderEntity vodProviderEntity);
}
