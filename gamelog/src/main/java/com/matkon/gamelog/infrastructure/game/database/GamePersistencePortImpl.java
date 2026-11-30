package com.matkon.gamelog.infrastructure.game.database;

import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.game.model.Game;
import com.matkon.gamelog.domain.game.model.GameSort;
import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.game.model.dashboard.RecentGameDto;
import com.matkon.gamelog.domain.game.model.dashboard.YearCompletionStatDto;
import com.matkon.gamelog.domain.game.ports.out.GamePersistencePort;
import com.matkon.gamelog.infrastructure.common.PageResults;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@AllArgsConstructor
class GamePersistencePortImpl implements GamePersistencePort {

    private final GameJpaRepository gameJpaRepository;
    private final GameMapper gameMapper;

    @Override
    public PageResult<Game> findGames(int page, int size, GameStatus status, String searchTerm, GameSort sortBy, String sortDirection) {
        String dbSearchTerm = (searchTerm == null || searchTerm.trim().isEmpty()) ? null : searchTerm;
        return PageResults.from(
                gameJpaRepository.findGamesByStatus(status, dbSearchTerm, sortBy.name(), sortDirection.toUpperCase(), PageRequest.of(page, size)),
                gameMapper::mapGameEntityToGame);
    }

    @Override
    public Optional<Game> findById(Long id) {
        return gameJpaRepository.findById(id).map(gameMapper::mapGameEntityToGame);
    }

    @Override
    public List<Game> findByStatusIn(Collection<GameStatus> statuses) {
        return gameJpaRepository.findByStatusIn(statuses).stream()
                .map(gameMapper::mapGameEntityToGame)
                .toList();
    }

    @Override
    public List<Game> findAll() {
        return gameJpaRepository.findAll().stream()
                .map(gameMapper::mapGameEntityToGame)
                .toList();
    }

    @Override
    public List<Game> findByIgdbIds(List<Long> igdbIds) {
        return gameJpaRepository.findByIgdbIdIn(igdbIds).stream()
                .map(gameMapper::mapGameEntityToGame)
                .toList();
    }

    @Override
    public boolean existsById(Long id) {
        return gameJpaRepository.existsById(id);
    }

    @Override
    public boolean existsByIgdbId(Long igdbId) {
        return gameJpaRepository.existsByIgdbId(igdbId);
    }

    @Override
    public Game save(Game game) {
        return gameMapper.mapGameEntityToGame(gameJpaRepository.saveAndFlush(gameMapper.mapGameToGameEntity(game)));
    }

    @Override
    public void deleteById(Long id) {
        gameJpaRepository.deleteById(id);
    }

    @Override
    public void updateSyncedFields(Game game) {
        gameJpaRepository.updateSyncedFields(game.getId(), game.getTitle(), game.getReleaseDate(), game.getImageUrl());
    }

    @Override
    public Map<GameStatus, Long> countByStatus() {
        Map<GameStatus, Long> countsByStatus = new HashMap<>();
        gameJpaRepository.countGamesByStatus()
                .forEach(statusCount -> countsByStatus.put(statusCount.status(), statusCount.count()));
        return countsByStatus;
    }

    @Override
    public Map<GameStatus, Long> sumPlayTimeByStatus() {
        Map<GameStatus, Long> hoursByStatus = new HashMap<>();
        gameJpaRepository.countGamesByStatus()
                .forEach(statusCount -> hoursByStatus.put(statusCount.status(), statusCount.hours()));
        return hoursByStatus;
    }

    @Override
    public List<YearCompletionStatDto> findCompletionsPerYear() {
        return gameJpaRepository.completionsPerYear();
    }

    @Override
    public List<RecentGameDto> findRecentlyUpdated(int limit) {
        return gameJpaRepository.recentlyUpdated(PageRequest.of(0, limit));
    }
}
