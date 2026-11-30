package com.matkon.gamelog.api.auth;

import com.jayway.jsonpath.JsonPath;
import com.matkon.gamelog.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.net.CookieManager;
import java.net.HttpCookie;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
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

    CookieManager cookieManager;
    HttpClient httpClient;

    @BeforeEach
    void setUp() {
        cookieManager = new CookieManager();
        httpClient = HttpClient.newBuilder().cookieHandler(cookieManager).build();
    }

    @Test
    void apiTest_shouldRequireLogin() throws Exception {
        assertEquals(401, send(get("/api/games")).statusCode());
        assertEquals(401, send(get("/api/auth/me")).statusCode());
    }

    @Test
    void apiDocsTest_shouldBeOpenWithoutLogin() throws Exception {
        assertEquals(200, send(get("/v3/api-docs")).statusCode());
    }

    @Test
    void loginTest_shouldStartASessionStoredInTheDatabase() throws Exception {
        HttpResponse<String> response = login(ADMIN_USERNAME, ADMIN_PASSWORD);

        assertEquals(200, response.statusCode());
        assertEquals(ADMIN_USERNAME, JsonPath.read(response.body(), "$.username"));
        assertEquals("ADMIN", JsonPath.read(response.body(), "$.role"));

        HttpResponse<String> me = send(get("/api/auth/me"));
        assertEquals(200, me.statusCode());
        assertEquals(ADMIN_USERNAME, JsonPath.read(me.body(), "$.username"));
        assertEquals(200, send(get("/api/vod-providers")).statusCode());

        Integer sessions = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM spring_session WHERE principal_name = ?", Integer.class, ADMIN_USERNAME);
        assertTrue(sessions != null && sessions > 0);
    }

    @Test
    void loginTest_shouldIgnoreUsernameCase() throws Exception {
        HttpResponse<String> response = login("ADMIN", ADMIN_PASSWORD);

        assertEquals(200, response.statusCode());
        assertEquals(ADMIN_USERNAME, JsonPath.read(response.body(), "$.username"));
    }

    @Test
    void loginTest_shouldRejectAWrongPassword() throws Exception {
        HttpResponse<String> response = login(ADMIN_USERNAME, "wrong-password");

        assertEquals(401, response.statusCode());
        assertEquals("Invalid username or password.", JsonPath.read(response.body(), "$.detail"));
        assertEquals(401, send(get("/api/auth/me")).statusCode());
    }

    @Test
    void loginTest_shouldRejectAnUnknownUser() throws Exception {
        HttpResponse<String> response = login("nobody", ADMIN_PASSWORD);

        assertEquals(401, response.statusCode());
        assertEquals("Invalid username or password.", JsonPath.read(response.body(), "$.detail"));
    }

    @Test
    void loginTest_shouldRequireTheCsrfToken() throws Exception {
        HttpResponse<String> response = send(post("/api/auth/login", credentials(ADMIN_USERNAME, ADMIN_PASSWORD)).build());

        assertEquals(403, response.statusCode());
        assertEquals(401, send(get("/api/auth/me")).statusCode());
    }

    @Test
    void logoutTest_shouldEndTheSession() throws Exception {
        login(ADMIN_USERNAME, ADMIN_PASSWORD);

        HttpResponse<String> response = send(post("/api/auth/logout", "").header("X-XSRF-TOKEN", csrfToken()).build());

        assertEquals(204, response.statusCode());
        assertEquals(401, send(get("/api/auth/me")).statusCode());
    }

    private HttpResponse<String> login(String username, String password) throws Exception {
        send(get("/api/auth/me"));
        return send(post("/api/auth/login", credentials(username, password)).header("X-XSRF-TOKEN", csrfToken()).build());
    }

    private String csrfToken() {
        return cookieManager.getCookieStore().getCookies().stream()
                .filter(cookie -> cookie.getName().equals("XSRF-TOKEN"))
                .map(HttpCookie::getValue)
                .findFirst()
                .orElseThrow();
    }

    private static String credentials(String username, String password) {
        return """
                {"username": "%s", "password": "%s"}
                """.formatted(username, password);
    }

    private HttpRequest get(String path) {
        return HttpRequest.newBuilder(uri(path)).GET().build();
    }

    private HttpRequest.Builder post(String path, String body) {
        return HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private URI uri(String path) {
        return URI.create("http://127.0.0.1:" + port + path);
    }

    private HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException {
        return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
