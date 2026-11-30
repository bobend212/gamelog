package com.matkon.gamelog.api.movie;

import com.matkon.gamelog.api.common.PageResponse;
import com.matkon.gamelog.api.common.VodProviderCountResponse;
import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.movie.ports.in.DeleteMovieUseCase;
import com.matkon.gamelog.domain.movie.model.MovieAvailability;
import com.matkon.gamelog.domain.movie.model.MovieSort;
import com.matkon.gamelog.domain.movie.ports.in.GetMovieGenresUseCase;
import com.matkon.gamelog.domain.movie.ports.in.GetMovieProvidersUseCase;
import com.matkon.gamelog.domain.movie.ports.in.GetMoviesUseCase;
import com.matkon.gamelog.domain.movie.ports.in.GetSingleMovieUseCase;
import com.matkon.gamelog.domain.movie.ports.in.SaveMovieUseCase;
import com.matkon.gamelog.domain.movie.ports.in.SearchMoviesUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/movies")
public class MovieController {

    private final GetMoviesUseCase getMoviesUseCase;
    private final GetMovieProvidersUseCase getMovieProvidersUseCase;
    private final GetMovieGenresUseCase getMovieGenresUseCase;
    private final GetSingleMovieUseCase getSingleMovieUseCase;
    private final SearchMoviesUseCase searchMoviesUseCase;
    private final SaveMovieUseCase saveMovieUseCase;
    private final DeleteMovieUseCase deleteMovieUseCase;
    private final MovieApiMapper movieApiMapper;

    @GetMapping()
    @Operation(summary = "Get ALL movies - with search by title, originalTitle and genres")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<PageResponse<MovieListResponse>> getMovies(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long provider,
            @RequestParam(defaultValue = "false") boolean subscribed,
            @RequestParam(required = false) Long genre,
            @RequestParam(defaultValue = "ALL") MovieAvailability availability,
            @RequestParam(defaultValue = "PL") ContentLanguage language,
            @RequestParam(defaultValue = "RELEASE_DATE") MovieSort sortBy,
            @RequestParam(defaultValue = "DESC") SortDirection sortDirection) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(PageResponse.from(
                        getMoviesUseCase.getMovies(page, size, search, provider, subscribed, genre, availability, language,
                                sortBy, sortDirection),
                        movie -> movieApiMapper.mapMovieToMovieListResponse(movie, language)));
    }

    @GetMapping("/providers")
    @Operation(summary = "Count movies per streaming service, optionally for one genre")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<List<VodProviderCountResponse>> getProviders(@RequestParam(required = false) Long genre) {
        return ResponseEntity.ok(getMovieProvidersUseCase.getProviders(genre).stream()
                .map(movieApiMapper::mapVodProviderCountToVodProviderCountResponse)
                .toList());
    }

    @GetMapping("/genres")
    @Operation(summary = "Count movies per genre, optionally for one streaming service or the subscribed ones")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<List<MovieGenreResponse>> getGenres(
            @RequestParam(required = false) Long provider,
            @RequestParam(defaultValue = "false") boolean subscribed,
            @RequestParam(defaultValue = "PL") ContentLanguage language) {
        return ResponseEntity.ok(getMovieGenresUseCase.getGenres(provider, subscribed).stream()
                .map(genreCount -> movieApiMapper.mapGenreCountToMovieGenreResponse(genreCount, language))
                .toList());
    }

    @GetMapping("/{id}")
    @Operation(summary = "[TMDB API] Get Movie by ID + fetch TMDB additional data")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<MovieResponse> getSingleMovie(@PathVariable Long id, @RequestParam(defaultValue = "PL") ContentLanguage language) {

        return ResponseEntity.status(HttpStatus.OK)
                .body(movieApiMapper.mapMovieToMovieResponse(
                        getSingleMovieUseCase.getSingleMovie(id, language), language));
    }

    @GetMapping("/search")
    @Operation(summary = "[TMDB API] Search movies - by query")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<List<MovieSearchResponse>> searchMovies(@RequestParam String query) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(searchMoviesUseCase.searchMovies(query)
                        .stream().map(movieApiMapper::mapMovieToMovieSearchResponse).toList());
    }

    @PostMapping("/{tmdbId}")
    @Operation(summary = "[TMDB API] Save movie - by tmdbId")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Successfully added to library."),
            @ApiResponse(responseCode = "409", description = "Conflict - The movie already exist in the db."),
            @ApiResponse(responseCode = "404", description = "Not Found - The movie does not exist in the API")
    })
    public ResponseEntity<MovieResponse> saveMovie(@PathVariable Long tmdbId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(movieApiMapper.mapMovieToMovieResponse(
                        saveMovieUseCase.saveMovie(tmdbId), ContentLanguage.PL));
    }

    @DeleteMapping("/{movieId}")
    @Operation(summary = "Delete Movie - by id")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Successfully removed movie from library."),
            @ApiResponse(responseCode = "404", description = "Not found - The movie was not found.")
    })
    public ResponseEntity<Void> deleteMovie(@PathVariable Long movieId) {
        deleteMovieUseCase.deleteMovie(movieId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}