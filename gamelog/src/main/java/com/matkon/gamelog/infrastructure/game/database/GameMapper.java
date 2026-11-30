package com.matkon.gamelog.infrastructure.game.database;

import com.matkon.gamelog.domain.game.model.Game;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface GameMapper {

    Game mapGameEntityToGame(GameEntity gameEntity);

    @Mapping(target = "userId", ignore = true)
    GameEntity mapGameToGameEntity(Game game);
}
