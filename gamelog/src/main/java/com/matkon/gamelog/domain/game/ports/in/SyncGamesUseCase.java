package com.matkon.gamelog.domain.game.ports.in;

import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.domain.common.sync.SyncResult;

import java.util.Collection;

public interface SyncGamesUseCase {

    SyncResult syncGamesByStatus(Collection<GameStatus> statuses);

    SyncResult syncAllGames();
}
