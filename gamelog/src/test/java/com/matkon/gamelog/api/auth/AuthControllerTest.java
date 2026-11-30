package com.matkon.gamelog.api.auth;

import com.jayway.jsonpath.JsonPath;
import com.matkon.gamelog.BrowserSession;
import com.matkon.gamelog.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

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
    void logoutTest_shouldEndTheSession() {
        browser.login(ADMIN_USERNAME, ADMIN_PASSWORD);

        HttpResponse<String> response = browser.post("/api/auth/logout", "");

        assertEquals(204, response.statusCode());
        assertEquals(401, browser.get("/api/auth/me").statusCode());
    }
}
