package com.matkon.gamelog;

import jakarta.servlet.http.Cookie;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.TestSecurityContextHolder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@TestConfiguration
class AuthenticatedMockMvcConfiguration {

    private static final String CSRF_TOKEN = "test-csrf-token";

    @Bean
    MockMvcBuilderCustomizer csrfTokenAndTestUserOnEveryRequest() {
        return builder -> builder
                .defaultRequest(get("/").cookie(new Cookie("XSRF-TOKEN", CSRF_TOKEN)).header("X-XSRF-TOKEN", CSRF_TOKEN))
                .alwaysDo(result -> SecurityContextHolder.setContext(TestSecurityContextHolder.getContext()));
    }
}
