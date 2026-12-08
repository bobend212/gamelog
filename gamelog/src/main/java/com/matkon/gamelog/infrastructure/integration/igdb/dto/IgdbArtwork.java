package com.matkon.gamelog.infrastructure.integration.igdb.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record IgdbArtwork(
        @JsonProperty("image_id")
        String imageId,
        @JsonProperty("artwork_type")
        Integer artworkType
) {
}
