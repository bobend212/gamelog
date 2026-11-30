package com.matkon.gamelog.api.common;

import org.jspecify.annotations.Nullable;

public record VodProviderCountResponse(long id, String name, @Nullable String logoPath, long count) {
}
