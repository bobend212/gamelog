package com.matkon.gamelog.infrastructure.movie.sync;

import com.matkon.gamelog.domain.common.sync.FieldDifference;
import com.matkon.gamelog.domain.common.sync.SyncResult;
import com.matkon.gamelog.domain.movie.model.Movie;
import com.matkon.gamelog.domain.movie.ports.out.MovieInfoPort;
import com.matkon.gamelog.domain.movie.sync.MovieFieldSyncStrategy;
import com.matkon.gamelog.domain.movie.sync.MovieSyncContext;
import com.matkon.gamelog.domain.movie.sync.MovieSyncStrategy;
import com.matkon.gamelog.infrastructure.common.ParallelFetcher;
import com.matkon.gamelog.infrastructure.movie.database.MovieJpaRepository;
import com.matkon.gamelog.infrastructure.movie.database.MovieMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Component
public class AllMoviesSyncStrategy implements MovieSyncStrategy {

    private final MovieInfoPort movieInfoPort;
    private final MovieJpaRepository movieJpaRepository;
    private final List<MovieFieldSyncStrategy> movieFieldSyncStrategies;
    private final MovieMapper movieMapper;

    public AllMoviesSyncStrategy(MovieInfoPort movieInfoPort, MovieJpaRepository movieJpaRepository, MovieMapper movieMapper) {
        this.movieInfoPort = movieInfoPort;
        this.movieJpaRepository = movieJpaRepository;
        this.movieMapper = movieMapper;
        this.movieFieldSyncStrategies = List.of(
                new MovieVodProvidersSyncStrategy()
        );
    }

    @Override
    public SyncResult sync(MovieSyncContext context) {
        if (!supports(context)) {
            throw new UnsupportedOperationException("Context not supported");
        }
        return syncAllMovies();
    }

    @Override
    public boolean supports(MovieSyncContext context) {
        return context.type() == MovieSyncContext.SyncType.ALL_MOVIES;
    }

    private SyncResult syncAllMovies() {
        int updatedCount = 0;
        List<FieldDifference> changes = new ArrayList<>();

        List<Movie> movies = movieJpaRepository.findAll()
                .stream()
                .map(movieMapper::mapMovieEntityToMovie)
                .toList();

        Map<Long, Set<String>> vodProvidersByTmdbId = ParallelFetcher.fetchAll(
                movies.stream().map(Movie::getTmdbId).toList(),
                movieInfoPort::getMovieVodProviders);

        for (Movie localMovie : movies) {
            Movie latestMovieData = Movie.builder()
                    .title(localMovie.getTitle())
                    .vodProviders(vodProvidersByTmdbId.get(localMovie.getTmdbId()))
                    .build();

            boolean changed = false;
            for (MovieFieldSyncStrategy fieldSyncStrategy : movieFieldSyncStrategies) {
                boolean thisChanged = fieldSyncStrategy.syncField(localMovie, latestMovieData)
                        .map(changes::add)
                        .orElse(false);
                changed = changed || thisChanged;
            }

            if (changed) {
                log.info("Update movie: {}", latestMovieData.getTitle());
                movieJpaRepository.save(movieMapper.mapMovieToMovieEntity(localMovie));
                updatedCount++;
            }
        }

        return new SyncResult(movies.size(), updatedCount, changes);
    }
}