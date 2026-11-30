package com.matkon.gamelog.api.common;

import org.jspecify.annotations.Nullable;

public record VodProviderResponse(long id, String name, @Nullable String logoPath) {
}
