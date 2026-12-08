package com.matkon.gamelog.infrastructure.tvshow.database;

import com.matkon.gamelog.domain.common.model.VodProvider;
import com.matkon.gamelog.domain.tvshow.model.Season;
import com.matkon.gamelog.domain.tvshow.model.TVShow;
import com.matkon.gamelog.infrastructure.common.database.VodProviderEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface TVShowMapper {

    TVShow mapTVShowEntityToTVShow(TVShowEntity tvShowEntity);

    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "seasons", ignore = true)
    @Mapping(target = "vodProviders", ignore = true)
    TVShowEntity mapTVShowToTVShowEntity(TVShow tvShow);

    VodProvider mapVodProviderEntityToVodProvider(VodProviderEntity vodProviderEntity);

    @Mapping(target = "tvShow", ignore = true)
    Season mapSeasonEntityToSeason(SeasonEntity seasonEntity);

    @Mapping(target = "userId", ignore = true)
    SeasonEntity mapSeasonToSeasonEntity(Season season);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "userId", ignore = true)
    @Mapping(target = "seasons", ignore = true)
    @Mapping(target = "vodProviders", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "trackingType", ignore = true)
    void updateEntityFromDomain(TVShow domain, @MappingTarget TVShowEntity entity);
}