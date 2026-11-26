package com.matkon.gamelog.api.game;

import com.matkon.gamelog.api.common.PageResponse;
import com.matkon.gamelog.api.game.dashboard.DashboardResponse;
import com.matkon.gamelog.domain.game.model.GameSort;
import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.game.model.GameUpdate;
import com.matkon.gamelog.domain.game.ports.in.DeleteGameUseCase;
import com.matkon.gamelog.domain.game.ports.in.GetGameDashboardUseCase;
import com.matkon.gamelog.domain.game.ports.in.GetGameDetailsUseCase;
import com.matkon.gamelog.domain.game.ports.in.GetGamesUseCase;
import com.matkon.gamelog.domain.game.ports.in.SaveGameUseCase;
import com.matkon.gamelog.domain.game.ports.in.SearchGamesUseCase;
import com.matkon.gamelog.domain.game.ports.in.UpdateGameUseCase;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@AllArgsConstructor
@RequestMapping("/api/games")
@CrossOrigin(origins = "*")
class GameController {

    private static final String ALL_STATUSES = "ALL";

    private final SearchGamesUseCase searchGamesUseCase;
    private final GetGamesUseCase getGamesUseCase;
    private final SaveGameUseCase saveGameUseCase;
    private final DeleteGameUseCase deleteGameUseCase;
    private final UpdateGameUseCase updateGameUseCase;
    private final GetGameDashboardUseCase getGameDashboardUseCase;
    private final GetGameDetailsUseCase getGameDetailsUseCase;
    private final GameApiMapper gameApiMapper;

    @GetMapping("/test")
    public String test() {
        return "Hello from backend!!";
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get dashboard data")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<DashboardResponse> dashboard() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(gameApiMapper.mapDashboardDtoToDashboardResponse(
                        getGameDashboardUseCase.getDashboard()));
    }

    @GetMapping("/details/{id}")
    @Operation(summary = "Get game details data")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<GameDetailsResponse> getGameDetails(@PathVariable Long id) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(gameApiMapper.mapGameDetailsToGameDetailsResponse(
                        getGameDetailsUseCase.getGameDetails(id)));
    }

    @GetMapping()
    @Operation(summary = "Get ALL games - by status and search query")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<PageResponse<GameResponse>> getGames(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "8") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = ALL_STATUSES) String status,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "DEFAULT") GameSort sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(PageResponse.from(
                        getGamesUseCase.getGames(page, size, parseStatus(status), search, sortBy, sortDirection),
                        gameApiMapper::mapGameToGameResponse));
    }

    @GetMapping("/wishlist")
    @Operation(summary = "Get only WISHLIST games - by search query")
    @ApiResponse(responseCode = "200", description = "Successfully retrieved")
    public ResponseEntity<PageResponse<GameWishlistResponse>> getWishlistGames(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "8") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "") String search
    ) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(PageResponse.from(
                        getGamesUseCase.getGames(page, size, GameStatus.WISHLIST, search, GameSort.DEFAULT, "DESC"),
                        gameApiMapper::mapGameToGameWishlistResponse));
    }

    @GetMapping("/search")
    @Operation(summary = "[IGDB API] Search games - by query")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully retrieved"),
            @ApiResponse(responseCode = "404", description = "Not found - Nothing found by query.")
    })
    public ResponseEntity<List<GameSearchResponse>> searchGames(@RequestParam String query) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(searchGamesUseCase.searchGames(query)
                        .stream().map(gameApiMapper::mapGameToGameSearchResponse).toList());
    }

    @PostMapping("/{externalId}")
    @Operation(summary = "[IGDB API] Save game - by externalId")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "201", description = "Successfully added to library."),
            @ApiResponse(responseCode = "409", description = "Conflict - The game already exist in the db."),
            @ApiResponse(responseCode = "404", description = "Not Found - The game does not exist in the API")
    })
    public ResponseEntity<GameResponse> saveGame(@PathVariable Long externalId, @RequestParam(defaultValue = "BACKLOG") GameStatus gameStatus) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(gameApiMapper.mapGameToGameResponse(
                        saveGameUseCase.saveGame(externalId, gameStatus)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete game - by id")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "204", description = "Successfully removed game from library."),
            @ApiResponse(responseCode = "404", description = "Not found - The game was not found.")
    })
    public ResponseEntity<Void> deleteGame(@PathVariable Long id) {
        deleteGameUseCase.deleteGame(id);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Update game - by id")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Successfully updated the game."),
            @ApiResponse(responseCode = "404", description = "Not found - The game was not found."),
    })
    public ResponseEntity<GameResponse> updateGame(@PathVariable Long id, @Valid @RequestBody GameUpdateRequest gameUpdateRequest) {

        GameUpdate gameUpdate = gameApiMapper.mapGameUpdateRequestToGameUpdate(gameUpdateRequest);
        return ResponseEntity.status(HttpStatus.OK)
                .body(gameApiMapper.mapGameToGameResponse(
                        updateGameUseCase.updateGame(id, gameUpdate)));

    }

    private static GameStatus parseStatus(String status) {
        if (status == null || status.isBlank() || ALL_STATUSES.equals(status)) {
            return null;
        }
        try {
            return GameStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid status: " + status);
        }
    }
}
