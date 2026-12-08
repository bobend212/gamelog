package com.matkon.gamelog.api.vodprovider;

import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.infrastructure.common.database.VodProviderSubscriptionJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static com.matkon.gamelog.IntegrationTestHelper.subscribeOnly;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class VodProviderControllerTest {

    private static final String VOD_PROVIDERS_API_URL = "/api/vod-providers";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    VodProviderSubscriptionJpaRepository vodProviderSubscriptionJpaRepository;

    @BeforeEach
    void setUp() {
        subscribeOnly(vodProviderSubscriptionJpaRepository);
    }

    @Test
    void getVodProvidersTest_shouldListServicesWithTheirSubscription() throws Exception {
        subscribeOnly(vodProviderSubscriptionJpaRepository, 1899L);

        mockMvc.perform(get(VOD_PROVIDERS_API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == 1899)].subscribed", contains(true)))
                .andExpect(jsonPath("$[?(@.id == 8)].name", contains("Netflix")))
                .andExpect(jsonPath("$[?(@.id == 8)].logoPath", contains(startsWith("/"))))
                .andExpect(jsonPath("$[?(@.id == 8)].subscribed", contains(false)));
    }

    @Test
    void updateSubscriptionTest_shouldSubscribeAndUnsubscribe() throws Exception {
        mockMvc.perform(patch(VOD_PROVIDERS_API_URL + "/{id}", 8L).param("subscribed", "true"))
                .andExpect(status().isNoContent());
        assertTrue(vodProviderSubscriptionJpaRepository.existsByProviderId(8L));

        mockMvc.perform(patch(VOD_PROVIDERS_API_URL + "/{id}", 8L).param("subscribed", "false"))
                .andExpect(status().isNoContent());
        assertFalse(vodProviderSubscriptionJpaRepository.existsByProviderId(8L));
    }

    @Test
    void updateSubscriptionTest_shouldReturnNotFoundForAnUnknownService() throws Exception {
        mockMvc.perform(patch(VOD_PROVIDERS_API_URL + "/{id}", 999999L).param("subscribed", "true"))
                .andExpect(status().isNotFound());
    }
}
