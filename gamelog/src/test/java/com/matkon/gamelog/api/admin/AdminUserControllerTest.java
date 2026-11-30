package com.matkon.gamelog.api.admin;

import com.matkon.gamelog.BrowserSession;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.game.model.GameStatus;
import com.matkon.gamelog.infrastructure.game.database.GameEntity;
import com.matkon.gamelog.infrastructure.game.database.GameJpaRepository;
import com.matkon.gamelog.infrastructure.user.database.UserEntity;
import com.matkon.gamelog.infrastructure.user.database.UserJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

import static com.matkon.gamelog.IntegrationTestHelper.ADMIN_USERNAME;
import static com.matkon.gamelog.IntegrationTestHelper.FAMILY_USERNAME;
import static com.matkon.gamelog.IntegrationTestHelper.familyUser;
import static com.matkon.gamelog.IntegrationTestHelper.runAs;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@IntegrationTest
class AdminUserControllerTest {

    private static final String USERS_URL = "/api/admin/users";
    private static final String NEW_USERNAME = "newbie";

    @LocalServerPort
    int port;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserJpaRepository userJpaRepository;

    @Autowired
    UserDetailsService userDetailsService;

    @Autowired
    GameJpaRepository gameJpaRepository;

    @Autowired
    JdbcTemplate jdbcTemplate;

    UserDetails family;
    Long familyId;

    @BeforeEach
    void setUp() {
        userJpaRepository.findByUsernameIgnoreCase(FAMILY_USERNAME).ifPresent(userJpaRepository::delete);
        userJpaRepository.findByUsernameIgnoreCase(NEW_USERNAME).ifPresent(userJpaRepository::delete);
        family = familyUser(userJpaRepository, userDetailsService);
        familyId = userJpaRepository.findByUsernameIgnoreCase(FAMILY_USERNAME).map(UserEntity::getId).orElseThrow();
    }

    @Test
    void getUsersTest_shouldListEveryUserWithTheSizeOfTheirLibrary() throws Exception {
        runAs(family, () -> {
            gameJpaRepository.save(game(1L));
            gameJpaRepository.save(game(2L));
        });

        mockMvc.perform(get(USERS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.username == 'family')].games", contains(2)))
                .andExpect(jsonPath("$[?(@.username == 'family')].role", contains("USER")))
                .andExpect(jsonPath("$[?(@.username == 'family')].enabled", contains(true)))
                .andExpect(jsonPath("$[?(@.username == 'family')].createdAt", contains(notNullValue())))
                .andExpect(jsonPath("$[?(@.username == 'admin')].role", contains("ADMIN")));
    }

    @Test
    void adminApiTest_shouldBeForbiddenForAUser() throws Exception {
        mockMvc.perform(get(USERS_URL).with(user(family)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(USERS_URL).with(user(family)).contentType(MediaType.APPLICATION_JSON)
                        .content(newUser(NEW_USERNAME, "newbie-password")))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(USERS_URL + "/{id}", familyId).with(user(family)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createUserTest_shouldCreateAnAccountThatCanLogIn() throws Exception {
        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(newUser(NEW_USERNAME, "newbie-password")))
                .andExpect(status().isCreated());

        assertEquals(200, new BrowserSession(port).login(NEW_USERNAME, "newbie-password").statusCode());
        mockMvc.perform(get(USERS_URL))
                .andExpect(jsonPath("$[?(@.username == 'newbie')].lastLoginAt", contains(notNullValue())))
                .andExpect(jsonPath("$[?(@.username == 'newbie')].games", contains(0)));
    }

    @Test
    void createUserTest_shouldRejectATakenUsernameInAnyCase() throws Exception {
        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(newUser("FAMILY", "family-password")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("User 'FAMILY' already exists."));
    }

    @Test
    void createUserTest_shouldRejectAnInvalidUsernameOrShortPassword() throws Exception {
        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(newUser("new user", "newbie-password")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post(USERS_URL).contentType(MediaType.APPLICATION_JSON)
                        .content(newUser(NEW_USERNAME, "short")))
                .andExpect(status().isBadRequest());
        assertTrue(userJpaRepository.findByUsernameIgnoreCase(NEW_USERNAME).isEmpty());
    }

    @Test
    void updateAccessTest_shouldBlockAUserAndEndTheirSession() throws Exception {
        setPassword(familyId, "family-password");
        BrowserSession browser = new BrowserSession(port);
        assertEquals(200, browser.login(FAMILY_USERNAME, "family-password").statusCode());
        assertEquals(200, browser.get("/api/auth/me").statusCode());

        mockMvc.perform(put(USERS_URL + "/{id}", familyId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\": \"USER\", \"enabled\": false}"))
                .andExpect(status().isNoContent());

        assertEquals(401, browser.get("/api/auth/me").statusCode());
        assertEquals(401, new BrowserSession(port).login(FAMILY_USERNAME, "family-password").statusCode());
        mockMvc.perform(get(USERS_URL))
                .andExpect(jsonPath("$[?(@.username == 'family')].enabled", contains(false)));
    }

    @Test
    void updateAccessTest_shouldMakeAUserAnAdmin() throws Exception {
        mockMvc.perform(put(USERS_URL + "/{id}", familyId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\": \"ADMIN\", \"enabled\": true}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(USERS_URL).with(user(userDetailsService.loadUserByUsername(FAMILY_USERNAME))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", hasItem(ADMIN_USERNAME)));
    }

    @Test
    void updateAccessTest_shouldNotLetTheAdminChangeThemselves() throws Exception {
        Long adminId = userJpaRepository.findByUsernameIgnoreCase(ADMIN_USERNAME).map(UserEntity::getId).orElseThrow();

        mockMvc.perform(put(USERS_URL + "/{id}", adminId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\": \"USER\", \"enabled\": false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("You cannot change your own role or block yourself."));
        mockMvc.perform(delete(USERS_URL + "/{id}", adminId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void setPasswordTest_shouldEndSessionsAndAcceptOnlyTheNewPassword() throws Exception {
        setPassword(familyId, "first-password");
        BrowserSession browser = new BrowserSession(port);
        browser.login(FAMILY_USERNAME, "first-password");

        setPassword(familyId, "second-password");

        assertEquals(401, browser.get("/api/auth/me").statusCode());
        assertEquals(401, new BrowserSession(port).login(FAMILY_USERNAME, "first-password").statusCode());
        assertEquals(200, new BrowserSession(port).login(FAMILY_USERNAME, "second-password").statusCode());
    }

    @Test
    void deleteUserTest_shouldDeleteTheUserWithTheirLibrary() throws Exception {
        runAs(family, () -> gameJpaRepository.save(game(1L)));

        mockMvc.perform(delete(USERS_URL + "/{id}", familyId))
                .andExpect(status().isNoContent());

        assertTrue(userJpaRepository.findById(familyId).isEmpty());
        assertEquals(0, jdbcTemplate.queryForObject("SELECT count(*) FROM games WHERE user_id = ?", Integer.class, familyId));
        mockMvc.perform(delete(USERS_URL + "/{id}", familyId))
                .andExpect(status().isNotFound());
    }

    private void setPassword(Long id, String password) throws Exception {
        mockMvc.perform(put(USERS_URL + "/{id}/password", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\": \"%s\"}".formatted(password)))
                .andExpect(status().isNoContent());
    }

    private static String newUser(String username, String password) {
        return """
                {"username": "%s", "password": "%s", "role": "USER"}
                """.formatted(username, password);
    }

    private static GameEntity game(Long igdbId) {
        GameEntity game = new GameEntity();
        game.setIgdbId(igdbId);
        game.setTitle("Game " + igdbId);
        game.setStatus(GameStatus.WISHLIST);
        return game;
    }
}
