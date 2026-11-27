package com.matkon.gamelog.api.movie;

import org.jspecify.annotations.Nullable;

public record MovieProviderResponse(String name, @Nullable String logoPath, long count) {
}
