package com.matkon.gamelog.infrastructure.integration.tmdb;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties(TmdbClientProperties.class)
class TmdbRestClientConfig {

    private static final String ACCEPT = "accept";
    private static final String APPLICATION_JSON = "application/json";

    @Bean
    @Qualifier("tmdbRestClient")
    RestClient tmdbRestClient(RestClient.Builder builder, TmdbClientProperties properties) {
        return builder
                .baseUrl(properties.getUrl())
                .defaultHeader(ACCEPT, APPLICATION_JSON)
                .defaultHeader("Authorization", "Bearer " + properties.getKey())
                .requestFactory(createRequestFactory(properties))
                .build();
    }

    private ClientHttpRequestFactory createRequestFactory(TmdbClientProperties properties) {
        Duration timeout = Duration.ofSeconds(properties.getTimeoutInSeconds());
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder()
                        .connectTimeout(timeout)
                        .build()
        );
        factory.setReadTimeout(timeout);
        return factory;
    }
}