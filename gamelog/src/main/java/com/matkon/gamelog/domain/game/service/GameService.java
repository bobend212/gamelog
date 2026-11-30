package com.matkon.gamelog.domain.game.service;

import com.matkon.gamelog.common.exception.ItemAlreadyExistsException;
import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.common.ports.out.UserScopePort;
import com.matkon.gamelog.domain.common.sync.FieldDifference;
import com.matkon.gamelog.domain.common.sync.FieldSync;
import com.matkon.gamelog.domain.common.sync.SyncResult;
import com.matkon.gamelog.domain.game.model.Game;
import com.matkon.gamelog.domain.game.model.GameDetailsDto;
import com.matkon.gamelog.domain.game.model.GameSort;
import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.game.model.GameUpdate;
import com.matkon.gamelog.domain.game.model.dashboard.DashboardDto;
import com.matkon.gamelog.domain.game.model.dashboard.GameStatsDto;
import com.matkon.gamelog.domain.game.model.dashboard.PlayTimeStatsDto;
import com.matkon.gamelog.domain.game.ports.in.DeleteGameUseCase;
import com.matkon.gamelog.domain.game.ports.in.GetGameDashboardUseCase;
import com.matkon.gamelog.domain.game.ports.in.GetGameDetailsUseCase;
import com.matkon.gamelog.domain.game.ports.in.GetGamesUseCase;
import com.matkon.gamelog.domain.game.ports.in.SaveGameUseCase;
import com.matkon.gamelog.domain.game.ports.in.SearchGamesUseCase;
import com.matkon.gamelog.domain.game.ports.in.SyncGamesUseCase;
import com.matkon.gamelog.domain.game.ports.in.UpdateGameUseCase;
import com.matkon.gamelog.domain.game.ports.out.GameInfoPort;
import com.matkon.gamelog.domain.game.ports.out.GamePersistencePort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class GameService implements SearchGamesUseCase, GetGamesUseCase, SaveGameUseCase, DeleteGameUseCase,
        UpdateGameUseCase, SyncGamesUseCase, GetGameDashboardUseCase, GetGameDetailsUseCase {

    private static final int RECENTLY_UPDATED_LIMIT = 6;

    private static final List<FieldSync<Game, ?>> SYNCED_FIELDS = List.of(
            new FieldSync<Game, LocalDate>("ReleaseDate", Game::getReleaseDate, Game::setReleaseDate, String::valueOf),
            new FieldSync<Game, String>("Title", Game::getTitle, Game::setTitle, Function.identity()),
            new FieldSync<Game, String>("ImageUrl", Game::getImageUrl, Game::setImageUrl, GameService::extractFileName)
    );

    private final GamePersistencePort gamePersistencePort;
    private final GameInfoPort gameInfoPort;
    private final UserScopePort userScopePort;

    @Override
    @Cacheable(value = "games_search_results")
    public List<Game> searchGames(String query) {
        List<Game> results = gameInfoPort.searchGames(query);
        Map<Long, Game> owned = gamePersistencePort.findByIgdbIds(results.stream().map(Game::getIgdbId).toList()).stream()
                .collect(Collectors.toMap(Game::getIgdbId, Function.identity(), (first, second) -> first));
        results.forEach(result -> Optional.ofNullable(owned.get(result.getIgdbId())).ifPresent(local -> {
            result.setId(local.getId());
            result.setStatus(local.getStatus());
        }));
        return results;
    }

    @Override
    public PageResult<Game> getGames(int page, int size, GameStatus status, String searchTerm, GameSort sortBy, String sortDirection) {
        return gamePersistencePort.findGames(page, size, status, searchTerm, sortBy, sortDirection);
    }

    @Override
    @CacheEvict(value = "games_search_results", allEntries = true)
    public Game saveGame(Long externalId, GameStatus gameStatus) {
        log.info("Saving game with externalId: {}", externalId);
        if (gamePersistencePort.existsByIgdbId(externalId)) {
            throw new ItemAlreadyExistsException(externalId);
        }

        Game game = Optional.ofNullable(gameInfoPort.getGame(externalId))
                .orElseThrow(() -> new ItemNotFoundException("Game with ID '%s' not found in external API".formatted(externalId)));
        game.setStatus(gameStatus);

        Game savedGame = gamePersistencePort.save(game);
        log.info("Game id={} title={} saved", savedGame.getId(), savedGame.getTitle());
        return savedGame;
    }

    @Override
    @CacheEvict(value = "games_search_results", allEntries = true)
    public void deleteGame(Long gameId) {
        log.info("Deleting game with id: {}", gameId);
        if (!gamePersistencePort.existsById(gameId)) {
            throw new ItemNotFoundException("Game with ID '%s' not found in the database".formatted(gameId));
        }
        gamePersistencePort.deleteById(gameId);
    }

    @Override
    @CacheEvict(value = "games_search_results", allEntries = true)
    @Transactional
    public Game updateGame(Long id, GameUpdate gameUpdate) {
        log.info("Updating game with id: {}", id);
        Game game = gamePersistencePort.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("Game not found with id: " + id));
        gameUpdate.applyTo(game);
        return gamePersistencePort.save(game);
    }

    @Override
    public SyncResult syncGamesByStatus(Collection<GameStatus> statuses) {
        log.info("Syncing games with statuses: {}", statuses);
        return userScopePort.acrossAllUsers(() -> syncGames(gamePersistencePort.findByStatusIn(statuses)));
    }

    @Override
    public SyncResult syncAllGames() {
        log.info("Syncing all games");
        return userScopePort.acrossAllUsers(() -> syncGames(gamePersistencePort.findAll()));
    }

    private SyncResult syncGames(List<Game> localGames) {
        List<Long> igdbIds = localGames.stream()
                .map(Game::getIgdbId)
                .filter(Objects::nonNull)
                .toList();
        Map<Long, Game> latestDataByIgdbId = gameInfoPort.getGames(igdbIds).stream()
                .collect(Collectors.toMap(Game::getIgdbId, Function.identity(), (first, second) -> first));

        int updatedCount = 0;
        List<FieldDifference> changes = new ArrayList<>();
        for (Game localGame : localGames) {
            Game latestData = latestDataByIgdbId.get(localGame.getIgdbId());
            if (latestData == null) continue;

            List<FieldDifference> gameChanges = SYNCED_FIELDS.stream()
                    .map(field -> field.sync(localGame, latestData, latestData.getTitle()))
                    .flatMap(Optional::stream)
                    .toList();

            if (!gameChanges.isEmpty()) {
                log.info("Updating game: {}", localGame.getTitle());
                gamePersistencePort.updateSyncedFields(localGame);
                changes.addAll(gameChanges);
                updatedCount++;
            }
        }

        log.info("Syncing games completed: processed={}, updated={}", localGames.size(), updatedCount);
        return new SyncResult(localGames.size(), updatedCount, changes);
    }

    @Override
    public DashboardDto getDashboard() {
        Map<GameStatus, Long> countsByStatus = gamePersistencePort.countByStatus();
        GameStatsDto stats = new GameStatsDto(
                countsByStatus.values().stream().mapToLong(Long::longValue).sum(),
                countsByStatus.getOrDefault(GameStatus.WISHLIST, 0L),
                countsByStatus.getOrDefault(GameStatus.PLAYING, 0L),
                countsByStatus.getOrDefault(GameStatus.COMPLETED, 0L),
                countsByStatus.getOrDefault(GameStatus.DROPPED, 0L),
                countsByStatus.getOrDefault(GameStatus.ONLINE, 0L)
        );
        Map<GameStatus, Long> hoursByStatus = gamePersistencePort.sumPlayTimeByStatus();
        PlayTimeStatsDto playTime = new PlayTimeStatsDto(
                hoursByStatus.values().stream().mapToLong(Long::longValue).sum(),
                hoursByStatus.getOrDefault(GameStatus.COMPLETED, 0L),
                hoursByStatus.getOrDefault(GameStatus.DROPPED, 0L)
        );

        return new DashboardDto(
                stats,
                playTime,
                gamePersistencePort.findCompletionsPerYear(),
                gamePersistencePort.findRecentlyUpdated(RECENTLY_UPDATED_LIMIT)
        );
    }

    @Override
    public GameDetailsDto getGameDetails(Long gameId) {
        Game game = gamePersistencePort.findById(gameId)
                .orElseThrow(() -> new ItemNotFoundException("Game not found with id: " + gameId));
        return new GameDetailsDto(game, gameInfoPort.getGameDetails(game.getIgdbId()));
    }

    private static String extractFileName(String url) {
        if (url == null || url.isEmpty()) {
            return "";
        }
        int lastSlash = url.lastIndexOf('/');
        return lastSlash >= 0 ? url.substring(lastSlash + 1) : url;
    }
}
