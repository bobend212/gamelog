package com.matkon.gamelog.domain.game.ports.out;

import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.game.model.Game;
import com.matkon.gamelog.domain.game.model.GameSort;
import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.game.model.dashboard.RecentGameDto;
import com.matkon.gamelog.domain.game.model.dashboard.YearCompletionStatDto;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface GamePersistencePort {

    PageResult<Game> findGames(int page, int size, GameStatus status, String searchTerm, GameSort sortBy, String sortDirection);

    Optional<Game> findById(Long id);

    List<Game> findByStatusIn(Collection<GameStatus> statuses);

    List<Game> findAll();

    List<Game> findByIgdbIds(List<Long> igdbIds);

    boolean existsById(Long id);

    boolean existsByIgdbId(Long igdbId);

    Game save(Game game);

    void deleteById(Long id);

    void updateSyncedFields(Game game);

    Map<GameStatus, Long> countByStatus();

    Map<GameStatus, Long> sumPlayTimeByStatus();

    List<YearCompletionStatDto> findCompletionsPerYear();

    List<RecentGameDto> findRecentlyUpdated(int limit);
}
