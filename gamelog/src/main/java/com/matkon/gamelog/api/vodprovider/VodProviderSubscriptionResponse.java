package com.matkon.gamelog.api.vodprovider;

import org.jspecify.annotations.Nullable;

public record VodProviderSubscriptionResponse(long id, String name, @Nullable String logoPath, boolean subscribed) {
}
