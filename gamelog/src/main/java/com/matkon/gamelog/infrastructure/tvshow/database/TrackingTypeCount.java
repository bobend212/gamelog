package com.matkon.gamelog.infrastructure.tvshow.database;

import com.matkon.gamelog.domain.tvshow.model.TrackingType;

public record TrackingTypeCount(TrackingType trackingType, long count) {
}
