package com.matkon.gamelog.infrastructure.integration.igdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record IgdbVideo(
        Long id,
        String name,
        @JsonProperty("video_id")
        String videoId
) {
}
