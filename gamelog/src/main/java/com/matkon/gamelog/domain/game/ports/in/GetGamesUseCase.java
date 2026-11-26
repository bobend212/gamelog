package com.matkon.gamelog.domain.game.ports.in;

import com.matkon.gamelog.domain.common.model.PageResult;
import com.matkon.gamelog.domain.game.model.Game;
import com.matkon.gamelog.domain.game.model.GameSort;
import com.matkon.gamelog.domain.game.model.GameStatus;

public interface GetGamesUseCase {

    PageResult<Game> getGames(int page, int size, GameStatus status, String searchTerm, GameSort sortBy, String sortDirection);
}
