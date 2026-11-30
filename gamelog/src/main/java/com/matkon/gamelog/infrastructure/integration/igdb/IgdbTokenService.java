package com.matkon.gamelog.infrastructure.integration.igdb;

import com.matkon.gamelog.infrastructure.integration.igdb.dto.TwitchTokenResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Instant;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@EnableConfigurationProperties(IgdbAuthProperties.class)
public class IgdbTokenService {

    private final RestClient.Builder builder;
    private final IgdbAuthProperties properties;

    private String accessToken;
    private Instant expiresAt;

    public synchronized String getValidToken() {
        if (accessToken == null || isExpired()) {
            refreshToken();
        }
        return accessToken;
    }

    public synchronized void invalidate(String rejectedToken) {
        if (Objects.equals(accessToken, rejectedToken)) {
            accessToken = null;
            expiresAt = null;
        }
    }

    private boolean isExpired() {
        return expiresAt == null || Instant.now().isAfter(expiresAt.minusSeconds(60));
    }

    private void refreshToken() {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", properties.getClientId());
        form.add("client_secret", properties.getClientSecret());
        form.add("grant_type", "client_credentials");

        TwitchTokenResponse response = builder.build().post()
                .uri(properties.getTokenUrl())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(TwitchTokenResponse.class);

        if (response == null || response.getAccess_token() == null || response.getExpires_in() == null) {
            throw new RestClientException("Invalid token response from Twitch");
        }

        this.accessToken = response.getAccess_token();
        this.expiresAt = Instant.now().plusSeconds(response.getExpires_in());
    }
}
