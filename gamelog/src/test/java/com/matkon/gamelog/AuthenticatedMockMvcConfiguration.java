package com.matkon.gamelog;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.context.TestSecurityContextHolder;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@TestConfiguration
class AuthenticatedMockMvcConfiguration {

    @Bean
    MockMvcBuilderCustomizer csrfTokenAndTestUserOnEveryRequest() {
        return builder -> builder
                .defaultRequest(get("/").with(csrf()))
                .alwaysDo(result -> SecurityContextHolder.setContext(TestSecurityContextHolder.getContext()));
    }
}
