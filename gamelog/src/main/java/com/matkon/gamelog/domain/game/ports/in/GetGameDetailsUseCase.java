package com.matkon.gamelog.domain.game.ports.in;

import com.matkon.gamelog.domain.game.model.GameDetailsDto;

public interface GetGameDetailsUseCase {

    GameDetailsDto getGameDetails(Long gameId);
}
