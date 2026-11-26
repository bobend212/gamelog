package com.matkon.gamelog.infrastructure.game.database;

import com.matkon.gamelog.common.exception.ItemAlreadyExistsException;
import com.matkon.gamelog.common.exception.ItemNotFoundException;
import com.matkon.gamelog.domain.common.sync.SyncResult;
import com.matkon.gamelog.domain.game.model.Game;
import com.matkon.gamelog.domain.game.model.GameDetails;
import com.matkon.gamelog.domain.game.model.GameDetailsDto;
import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.game.model.GameSort;
import com.matkon.gamelog.domain.game.model.GameUpdate;
import com.matkon.gamelog.domain.game.model.dashboard.DashboardDto;
import com.matkon.gamelog.domain.game.model.dashboard.GameStatsDto;
import com.matkon.gamelog.domain.game.ports.out.GameInfoPort;
import com.matkon.gamelog.domain.game.ports.out.GamePersistencePort;
import com.matkon.gamelog.domain.game.sync.GameSyncStrategy;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

@Slf4j
@Component
@AllArgsConstructor
class GamePersistencePortImpl implements GamePersistencePort {

    private final GameJpaRepository gameJpaRepository;
    private final GameMapper gameMapper;
    private final GameInfoPort gameInfoPort;
    private final GameSyncStrategy syncStrategy;

    @Override
    public Page<Game> getGames(int page, int size, String status, String searchTerm, GameSort sortBy, String sortDirection) {
        log.info("Getting games with status: {}, searchTerm: {}", status, searchTerm);
        Pageable pageable = PageRequest.of(page, size);

        GameStatus dbStatus;
        if (status == null || "ALL".equals(status) || status.trim().isEmpty()) {
            dbStatus = null;
        } else {
            try {
                dbStatus = GameStatus.valueOf(status.toUpperCase());
            } catch (IllegalArgumentException e) {
                log.error("Invalid status: {}", status);
                throw new IllegalArgumentException("Invalid status: " + status);
            }
        }

        String dbSearchTerm = (searchTerm == null || searchTerm.trim().isEmpty()) ? null : searchTerm;

        Page<GameEntity> games = gameJpaRepository.findGamesByStatus(dbStatus, dbSearchTerm, sortBy.name(), sortDirection.toUpperCase(), pageable);
        return games.map(gameMapper::mapGameEntityToGame);
    }

    @Override
    public Game saveGame(Long externalId, GameStatus gameStatus) {
        log.info("Saving game with externalId: {}", externalId);
        gameJpaRepository.findByIgdbId(externalId)
                .ifPresent(game -> {
                    log.error("Game already exists with externalId: {}", externalId);
                    throw new ItemAlreadyExistsException(externalId);
                });

        Game game = Optional.ofNullable(gameInfoPort.getGame(externalId))
                .orElseThrow(() -> new ItemNotFoundException("Game with ID '%s' not found in external API".formatted(externalId)));

        game.setStatus(gameStatus);
        GameEntity savedGameEntity = gameJpaRepository.save(gameMapper.mapGameToGameEntity(game));

        log.info("Game id={} title={} saved", savedGameEntity.getId(), savedGameEntity.getTitle());
        return gameMapper.mapGameEntityToGame(savedGameEntity);
    }

    @Override
    public void deleteGame(Long gameId) {
        log.info("Deleting game with id: {}", gameId);
        if (!gameJpaRepository.existsById(gameId)) {
            log.error("Game with id: {} not found in the database", gameId);
            throw new ItemNotFoundException("Game with ID '%s' not found in the database".formatted(gameId));
        }
        gameJpaRepository.deleteById(gameId);
    }

    @Override
    @Transactional
    public Game updateGame(Long id, GameUpdate updateRequest) {
        log.info("Updating game with id: {}", id);
        GameEntity existingGameEntity = gameJpaRepository.findById(id)
                .orElseThrow(() -> new ItemNotFoundException("Game not found with id: " + id));

        applyIfPresent(updateRequest.getPlatform(), existingGameEntity::setPlatform);
        Optional.ofNullable(updateRequest.getStatus()).ifPresent(existingGameEntity::setStatus);
        applyIfPresent(updateRequest.getRating(), existingGameEntity::setRating);
        applyIfPresent(updateRequest.getNotes(), existingGameEntity::setNotes);
        applyIfPresent(updateRequest.getCompletedAt(), existingGameEntity::setCompletedAt);
        Optional.ofNullable(updateRequest.getFavourite()).ifPresent(existingGameEntity::setFavourite);
        applyIfPresent(updateRequest.getPlayTime(), existingGameEntity::setPlayTime);

        return gameMapper.mapGameEntityToGame(existingGameEntity);
    }

    @Override
    public SyncResult syncGamesByStatus(GameStatus status) {
        log.info("Syncing games with status: {}", status);
        return syncStrategy.sync(gameJpaRepository.findByStatus(status).stream()
                .map(gameMapper::mapGameEntityToGame)
                .toList());
    }

    @Override
    public DashboardDto getDashboard() {
        log.info("Getting dashboard");
        Map<GameStatus, Long> countsByStatus = new HashMap<>();
        gameJpaRepository.countGamesByStatus()
                .forEach(statusCount -> countsByStatus.put(statusCount.status(), statusCount.count()));

        GameStatsDto stats = new GameStatsDto(
                countsByStatus.values().stream().mapToLong(Long::longValue).sum(),
                countsByStatus.getOrDefault(GameStatus.WISHLIST, 0L),
                countsByStatus.getOrDefault(GameStatus.BACKLOG, 0L),
                countsByStatus.getOrDefault(GameStatus.PLAYING, 0L),
                countsByStatus.getOrDefault(GameStatus.COMPLETED, 0L),
                countsByStatus.getOrDefault(GameStatus.DROPPED, 0L),
                countsByStatus.getOrDefault(GameStatus.ONLINE, 0L)
        );

        return new DashboardDto(
                stats,
                gameJpaRepository.completionsPerYear(),
                gameJpaRepository.recentlyUpdated(PageRequest.of(0, 6))
        );
    }

    @Override
    public GameDetailsDto getGameDetails(Long gameId) {

        GameEntity existingGameEntity = gameJpaRepository.findById(gameId)
                .orElseThrow(() -> new ItemNotFoundException("Game not found with id: " + gameId));

        Game game = gameMapper.mapGameEntityToGame(existingGameEntity);

        GameDetails externalDetails = gameInfoPort.getGameDetails(game.getIgdbId());

        if (externalDetails == null) {
            return new GameDetailsDto(game, null);
        }

        return new GameDetailsDto(game, externalDetails);
    }

    private static <T> void applyIfPresent(Optional<T> value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value.orElse(null));
        }
    }
}
