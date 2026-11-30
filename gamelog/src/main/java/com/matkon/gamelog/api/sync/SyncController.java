package com.matkon.gamelog.api.sync;

import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.game.ports.in.SyncGamesUseCase;
import com.matkon.gamelog.domain.movie.ports.in.SyncAllMoviesUseCase;
import com.matkon.gamelog.domain.movie.ports.in.SyncSingleMovieUseCase;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.domain.tvshow.ports.in.SyncTVShowsUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/sync")
public class SyncController {

    private final SyncGamesUseCase syncGamesUseCase;
    private final SyncAllMoviesUseCase syncAllMoviesUseCase;
    private final SyncSingleMovieUseCase syncSingleMovieUseCase;
    private final SyncTVShowsUseCase syncTVShowsUseCase;
    private final SyncApiMapper syncApiMapper;

    @PatchMapping("/games")
    @Operation(summary = "[IGDB API] Sync games data with IGDB API - by one or more statuses")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<SyncResponse> syncGames(@RequestParam(defaultValue = "WISHLIST") List<GameStatus> status) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(syncApiMapper.mapSyncResultToSyncResponse(
                        syncGamesUseCase.syncGamesByStatus(status)));
    }

    @PatchMapping("/games/all")
    @Operation(summary = "[IGDB API] Sync all games with IGDB API")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<SyncResponse> syncAllGames() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(syncApiMapper.mapSyncResultToSyncResponse(
                        syncGamesUseCase.syncAllGames()));
    }

    @PatchMapping("/movies")
    @Operation(summary = "[TMDB API] Sync all movies")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<SyncResponse> syncMovies() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(syncApiMapper.mapSyncResultToSyncResponse(
                        syncAllMoviesUseCase.syncAllMovies()));
    }

    @PatchMapping("/movies/{movieId}")
    @Operation(summary = "[TMDB API] Sync single movie - by movieId")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<SyncResponse> syncSingleMovie(@PathVariable Long movieId) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(syncApiMapper.mapSyncResultToSyncResponse(
                        syncSingleMovieUseCase.syncSingleMovie(movieId)));
    }

    @PatchMapping("/tv-shows")
    @Operation(summary = "[TMDB API] Sync TV Shows data with TMDB API - by trackingType")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<SyncResponse> syncTVShows(@RequestParam(defaultValue = "WATCHING") TrackingType trackingType) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(syncApiMapper.mapSyncResultToSyncResponse(
                        syncTVShowsUseCase.syncTVShowsByTrackingType(trackingType)));
    }

    @PatchMapping("/tv-shows/all")
    @Operation(summary = "[TMDB API] Sync all TV Shows with TMDB API")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<SyncResponse> syncAllTVShows() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(syncApiMapper.mapSyncResultToSyncResponse(
                        syncTVShowsUseCase.syncAllTVShows()));
    }
}