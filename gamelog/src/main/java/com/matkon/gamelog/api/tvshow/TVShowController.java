package com.matkon.gamelog.api.tvshow;

import com.matkon.gamelog.api.common.PageResponse;
import com.matkon.gamelog.api.common.VodProviderCountResponse;
import com.matkon.gamelog.domain.common.model.ContentLanguage;
import com.matkon.gamelog.domain.common.model.SortDirection;
import com.matkon.gamelog.domain.tvshow.model.TVShowSort;
import com.matkon.gamelog.domain.tvshow.model.TrackingType;
import com.matkon.gamelog.domain.tvshow.ports.in.DeleteTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetSeasonEpisodesUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetSingleTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetTVShowDetailsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetTVShowProvidersUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetTVShowStatsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.GetTVShowsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.RateSeasonTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.SaveTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.SearchTVShowsUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.SetWatchCountTVShowUseCase;
import com.matkon.gamelog.domain.tvshow.ports.in.UpdateTrackingTypeTVShowUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/tv-shows")
public class TVShowController {

    private final GetTVShowsUseCase getTVShowsUseCase;
    private final GetSingleTVShowUseCase getSingleTVShowUseCase;
    private final SearchTVShowsUseCase searchTVShowsUseCase;
    private final SaveTVShowUseCase saveTVShowUseCase;
    private final DeleteTVShowUseCase deleteTVShowUseCase;
    private final UpdateTrackingTypeTVShowUseCase updateTrackingTypeUseCase;
    private final RateSeasonTVShowUseCase rateSeasonUseCase;
    private final SetWatchCountTVShowUseCase setWatchCountUseCase;
    private final GetTVShowStatsUseCase getTVShowStatsUseCase;
    private final GetTVShowProvidersUseCase getTVShowProvidersUseCase;
    private final GetSeasonEpisodesUseCase getSeasonEpisodesUseCase;
    private final GetTVShowDetailsUseCase getTVShowDetailsUseCase;
    private final TVShowApiMapper tvShowApiMapper;

    @GetMapping
    @Operation(summary = "Get ALL TV Shows + filter by TrackingType and search by title")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<PageResponse<TVShowListResponse>> getAllTVShows(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long provider,
            @RequestParam(defaultValue = "false") boolean subscribed,
            @RequestParam(defaultValue = "") TrackingType trackingType,
            @RequestParam(defaultValue = "UPDATED_AT") TVShowSort sortBy,
            @RequestParam(defaultValue = "DESC") SortDirection sortDirection,
            @RequestParam(defaultValue = "PL") ContentLanguage language) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(PageResponse.from(
                        getTVShowsUseCase.getAllTVShows(page, size, search, provider, subscribed, trackingType, sortBy,
                                sortDirection, language),
                        tvShowApiMapper::mapTVShowToTVShowListResponse));
    }

    @GetMapping("/stats")
    @Operation(summary = "Count TV Shows per tracking type, optionally for one streaming service or the subscribed ones")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<TVShowStatsResponse> getStats(
            @RequestParam(required = false) Long provider,
            @RequestParam(defaultValue = "false") boolean subscribed) {
        return ResponseEntity.ok(tvShowApiMapper.mapTVShowStatsToTVShowStatsResponse(
                getTVShowStatsUseCase.getStats(provider, subscribed)));
    }

    @GetMapping("/providers")
    @Operation(summary = "Count TV Shows per streaming service, optionally for one tracking type")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<List<VodProviderCountResponse>> getProviders(
            @RequestParam(defaultValue = "") TrackingType trackingType) {
        return ResponseEntity.ok(getTVShowProvidersUseCase.getProviders(trackingType).stream()
                .map(tvShowApiMapper::mapVodProviderCountToVodProviderCountResponse)
                .toList());
    }

    @GetMapping("/{tvShowId}")
    @Operation(summary = "Get TV Show by Id")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<TVShowResponse> getSingleTVShow(@PathVariable Long tvShowId) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(tvShowApiMapper.mapTVShowToTVShowResponse(
                        getSingleTVShowUseCase.getSingleTVShow(tvShowId)));
    }

    @GetMapping("/{tvShowId}/seasons/{seasonNumber}/episodes")
    @Operation(summary = "[TMDB API] Get episodes of a season")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved"),
            @ApiResponse(responseCode = "404", description = "Not Found - TV Show or season does not exist")
    })
    public ResponseEntity<List<EpisodeResponse>> getSeasonEpisodes(@PathVariable Long tvShowId,
                                                                   @PathVariable int seasonNumber,
                                                                   @RequestParam(defaultValue = "PL") ContentLanguage language) {
        return ResponseEntity.ok(getSeasonEpisodesUseCase.getSeasonEpisodes(tvShowId, seasonNumber, language).stream()
                .map(tvShowApiMapper::mapEpisodeToEpisodeResponse)
                .toList());
    }

    @GetMapping("/{tvShowId}/details")
    @Operation(summary = "[TMDB API] Get TV Show overview, trailer and backdrops")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved"),
            @ApiResponse(responseCode = "404", description = "Not Found - TV Show does not exist")
    })
    public ResponseEntity<TVShowDetailsResponse> getTVShowDetails(@PathVariable Long tvShowId,
                                                                  @RequestParam(defaultValue = "PL") ContentLanguage language) {
        return ResponseEntity.ok(tvShowApiMapper.mapTVShowDetailsToTVShowDetailsResponse(
                getTVShowDetailsUseCase.getDetails(tvShowId, language)));
    }

    @GetMapping("/search")
    @Operation(summary = "[TMDB API] Search TV Shows - by query")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<List<TVShowSearchResponse>> searchTVShow(@RequestParam String query) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(searchTVShowsUseCase.searchTVShows(query)
                        .stream().map(tvShowApiMapper::mapTVShowToTVShowSearchResponse).toList());
    }

    @PostMapping("/{tmdbId}")
    @Operation(summary = "[TMDB API] Save TV Show - by tmdbId")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Successfully added to library."),
            @ApiResponse(responseCode = "409", description = "Conflict - The item already exist in the db."),
            @ApiResponse(responseCode = "404", description = "Not Found - The item does not exist in the API")
    })
    public ResponseEntity<TVShowResponse> saveTVShow(@PathVariable Long tmdbId,
                                                     @RequestParam(defaultValue = "WATCHING") TrackingType trackingType) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(tvShowApiMapper.mapTVShowToTVShowResponse(
                        saveTVShowUseCase.saveTVShow(tmdbId, trackingType)));
    }

    @DeleteMapping("/{tvShowId}")
    @Operation(summary = "Delete TV Show - by ID")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Successfully removed item from library."),
            @ApiResponse(responseCode = "404", description = "Not found - Item was not found.")
    })
    public ResponseEntity<Void> deleteTVShow(@PathVariable Long tvShowId) {
        deleteTVShowUseCase.deleteTVShow(tvShowId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{tvShowId}")
    @Operation(summary = "Update tracking type")
    public ResponseEntity<Void> updateTrackingType(
            @PathVariable Long tvShowId,
            @RequestParam TrackingType trackingType) {
        updateTrackingTypeUseCase.updateTrackingType(tvShowId, trackingType);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/season/{seasonId}/rate")
    @Operation(summary = "Rate season")
    public ResponseEntity<Void> rateSeason(
            @PathVariable Long seasonId,
            @RequestParam(required = false) @DecimalMin("0.0") @DecimalMax("10.0") Double rating) {
        rateSeasonUseCase.rateSeason(seasonId, rating);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/season/{seasonId}/watched")
    @Operation(summary = "Set watched count for season")
    public ResponseEntity<Void> setWatchedCount(
            @PathVariable Long seasonId,
            @RequestParam(required = false) @Min(0) Integer count) {
        setWatchCountUseCase.setWatchedCount(seasonId, count);
        return ResponseEntity.ok().build();
    }
}