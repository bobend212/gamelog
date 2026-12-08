package com.matkon.gamelog.api.auth;

import com.jayway.jsonpath.JsonPath;
import com.matkon.gamelog.BrowserSession;
import com.matkon.gamelog.IntegrationTest;
import com.matkon.gamelog.domain.user.model.Role;
import com.matkon.gamelog.infrastructure.user.database.UserEntity;
import com.matkon.gamelog.infrastructure.user.database.UserJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@IntegrationTest
class AuthControllerTest {

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_PASSWORD = "admin-password";

    @LocalServerPort
    int port;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    UserJpaRepository userJpaRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    BrowserSession browser;

    @BeforeEach
    void setUp() {
        browser = new BrowserSession(port);
    }

    @Test
    void apiTest_shouldRequireLogin() {
        assertEquals(401, browser.get("/api/games").statusCode());
        assertEquals(401, browser.get("/api/auth/me").statusCode());
    }

    @Test
    void apiDocsTest_shouldBeOpenWithoutLogin() {
        assertEquals(200, browser.get("/v3/api-docs").statusCode());
    }

    @Test
    void loginTest_shouldStartASessionStoredInTheDatabase() {
        HttpResponse<String> response = browser.login(ADMIN_USERNAME, ADMIN_PASSWORD);

        assertEquals(200, response.statusCode());
        assertEquals(ADMIN_USERNAME, JsonPath.read(response.body(), "$.username"));
        assertEquals("ADMIN", JsonPath.read(response.body(), "$.role"));

        HttpResponse<String> me = browser.get("/api/auth/me");
        assertEquals(200, me.statusCode());
        assertEquals(ADMIN_USERNAME, JsonPath.read(me.body(), "$.username"));
        assertEquals(200, browser.get("/api/vod-providers").statusCode());

        Integer sessions = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM spring_session WHERE principal_name = ?", Integer.class, ADMIN_USERNAME);
        assertTrue(sessions != null && sessions > 0);
    }

    @Test
    void loginTest_shouldIgnoreUsernameCase() {
        HttpResponse<String> response = browser.login("ADMIN", ADMIN_PASSWORD);

        assertEquals(200, response.statusCode());
        assertEquals(ADMIN_USERNAME, JsonPath.read(response.body(), "$.username"));
    }

    @Test
    void loginTest_shouldRejectAWrongPassword() {
        HttpResponse<String> response = browser.login(ADMIN_USERNAME, "wrong-password");

        assertEquals(401, response.statusCode());
        assertEquals("Invalid username or password.", JsonPath.read(response.body(), "$.detail"));
        assertEquals(401, browser.get("/api/auth/me").statusCode());
    }

    @Test
    void loginTest_shouldRejectAnUnknownUser() {
        HttpResponse<String> response = browser.login("nobody", ADMIN_PASSWORD);

        assertEquals(401, response.statusCode());
        assertEquals("Invalid username or password.", JsonPath.read(response.body(), "$.detail"));
    }

    @Test
    void loginTest_shouldRequireTheCsrfToken() {
        HttpResponse<String> response = browser.postWithoutCsrfToken("/api/auth/login", """
                {"username": "%s", "password": "%s"}
                """.formatted(ADMIN_USERNAME, ADMIN_PASSWORD));

        assertEquals(403, response.statusCode());
        assertEquals(401, browser.get("/api/auth/me").statusCode());
    }

    @Test
    void changePasswordTest_shouldKeepThisSessionAndEndTheOthers() {
        userJpaRepository.findByUsernameIgnoreCase("changer").ifPresent(userJpaRepository::delete);
        userJpaRepository.save(new UserEntity("changer", passwordEncoder.encode("old-password"), Role.USER, true));
        BrowserSession otherDevice = new BrowserSession(port);
        assertEquals(200, browser.login("changer", "old-password").statusCode());
        assertEquals(200, otherDevice.login("changer", "old-password").statusCode());

        HttpResponse<String> wrong = browser.put("/api/auth/password", passwords("wrong-password", "new-password"));
        assertEquals(400, wrong.statusCode());
        assertEquals("Your current password is wrong.", JsonPath.read(wrong.body(), "$.detail"));

        assertEquals(204, browser.put("/api/auth/password", passwords("old-password", "new-password")).statusCode());
        assertEquals(200, browser.get("/api/auth/me").statusCode());
        assertEquals(401, otherDevice.get("/api/auth/me").statusCode());
        assertEquals(401, new BrowserSession(port).login("changer", "old-password").statusCode());
        assertEquals(200, new BrowserSession(port).login("changer", "new-password").statusCode());
    }

    @Test
    void changePasswordTest_shouldRejectAShortNewPassword() {
        browser.login(ADMIN_USERNAME, ADMIN_PASSWORD);

        assertEquals(400, browser.put("/api/auth/password", passwords(ADMIN_PASSWORD, "short")).statusCode());
        assertEquals(200, new BrowserSession(port).login(ADMIN_USERNAME, ADMIN_PASSWORD).statusCode());
    }

    @Test
    void logoutTest_shouldEndTheSession() {
        browser.login(ADMIN_USERNAME, ADMIN_PASSWORD);

        HttpResponse<String> response = browser.post("/api/auth/logout", "");

        assertEquals(204, response.statusCode());
        assertEquals(401, browser.get("/api/auth/me").statusCode());
    }

    private static String passwords(String currentPassword, String newPassword) {
        return """
                {"currentPassword": "%s", "newPassword": "%s"}
                """.formatted(currentPassword, newPassword);
    }
}
