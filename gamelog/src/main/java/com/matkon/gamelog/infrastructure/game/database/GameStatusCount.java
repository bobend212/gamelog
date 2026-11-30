package com.matkon.gamelog.infrastructure.game.database;

import com.matkon.gamelog.domain.game.model.GameStatus;

public record GameStatusCount(GameStatus status, long count, long hours) {
}
