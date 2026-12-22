package com.egrisar.recettes.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.egrisar.recettes.AbstractIntegrationTest;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestMailConfig.class)
class AuthApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void inscriptionVerificationConnexionEtProfil() {
        String email = uniqueEmail();
        assertThat(post("/api/v1/auth/register", register(email)).statusCode()).isEqualTo(202);
        assertThat(mail.codeFor(email)).matches("\\d{6}");

        assertThat(post("/api/v1/auth/verify-email", verify(email, mail.codeFor(email))).statusCode()).isEqualTo(204);

        HttpResponse<String> login = post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE"));
        assertThat(login.statusCode()).isEqualTo(200);
        String accessToken = extract(login.body(), "accessToken");

        HttpResponse<String> me = get("/api/v1/users/me", accessToken);
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(me.body()).contains("\"emailVerified\":true").contains(email);
    }

    @Test
    void codeIncorrectEstRefuse() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", register(email));
        HttpResponse<String> response = post("/api/v1/auth/verify-email", verify(email, "000000"));
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"INVALID_CODE\"");
    }

    @Test
    void connexionAvantVerificationEstAutoriseeMaisPasLeProfilVerifie() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", register(email));
        HttpResponse<String> login = post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE"));
        assertThat(login.statusCode()).isEqualTo(200);
        HttpResponse<String> me = get("/api/v1/users/me", extract(login.body(), "accessToken"));
        assertThat(me.body()).contains("\"emailVerified\":false");
    }

    @Test
    void mauvaisMotDePasseEstRefuse() {
        String email = uniqueEmail();
        registerAndVerify(email);
        HttpResponse<String> response = post("/api/v1/auth/login", login(email, "autre-mot-de-passe", "MOBILE"));
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).contains("\"code\":\"INVALID_CREDENTIALS\"");
    }

    @Test
    void refreshTokenEstRotatifEtLaReutilisationRevoqueLaSession() {
        String email = uniqueEmail();
        registerAndVerify(email);
        String refresh1 = extract(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).body(), "refreshToken");

        HttpResponse<String> rotated = post("/api/v1/auth/refresh", "{\"refreshToken\":\"" + refresh1 + "\"}");
        assertThat(rotated.statusCode()).isEqualTo(200);
        String refresh2 = extract(rotated.body(), "refreshToken");
        assertThat(refresh2).isNotEqualTo(refresh1);

        HttpResponse<String> reuse = post("/api/v1/auth/refresh", "{\"refreshToken\":\"" + refresh1 + "\"}");
        assertThat(reuse.statusCode()).isEqualTo(401);
        assertThat(reuse.body()).contains("\"code\":\"REFRESH_TOKEN_REUSED\"");

        HttpResponse<String> afterReuse = post("/api/v1/auth/refresh", "{\"refreshToken\":\"" + refresh2 + "\"}");
        assertThat(afterReuse.statusCode()).isEqualTo(401);
    }

    @Test
    void clientWebRecoitLeRefreshTokenDansUnCookieHttpOnly() {
        String email = uniqueEmail();
        registerAndVerify(email);

        HttpResponse<String> login = post("/api/v1/auth/login", login(email, PASSWORD, "WEB"));
        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(login.body()).doesNotContain("\"refreshToken\":\"");
        String setCookie = login.headers().firstValue("Set-Cookie").orElse("");
        assertThat(setCookie).contains("refresh_token=").contains("HttpOnly").contains("SameSite=Strict");

        String cookieValue = setCookie.substring(setCookie.indexOf('=') + 1, setCookie.indexOf(';'));
        HttpResponse<String> refresh = send(HttpRequest.newBuilder(uri("/api/v1/auth/refresh"))
                .header("Cookie", "refresh_token=" + cookieValue)
                .POST(HttpRequest.BodyPublishers.noBody()));
        assertThat(refresh.statusCode()).isEqualTo(200);
    }

    @Test
    void profilSansTokenEstRefuse() {
        assertThat(get("/api/v1/users/me", null).statusCode()).isEqualTo(401);
    }

    @Test
    void inscriptionDoubleRenvoieLaMemeReponseSansNouveauCode() {
        String email = uniqueEmail();
        assertThat(post("/api/v1/auth/register", register(email)).statusCode()).isEqualTo(202);
        String firstCode = mail.codeFor(email);
        assertThat(post("/api/v1/auth/register", register(email)).statusCode()).isEqualTo(202);
        assertThat(mail.codeFor(email)).isEqualTo(firstCode);
    }

    private void registerAndVerify(String email) {
        post("/api/v1/auth/register", register(email));
        post("/api/v1/auth/verify-email", verify(email, mail.codeFor(email)));
    }

    private static String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@exemple.test";
    }

    private static String register(String email) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}";
    }

    private static String verify(String email, String code) {
        return "{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}";
    }

    private static String login(String email, String password, String client) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"client\":\"" + client + "\"}";
    }

    private static String extract(String body, String field) {
        Matcher matcher = Pattern.compile("\"" + field + "\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
        return matcher.find() ? matcher.group(1) : null;
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private HttpResponse<String> post(String path, String json) {
        return send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    private HttpResponse<String> get(String path, String bearer) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).GET();
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        return send(builder);
    }

    private HttpResponse<String> send(HttpRequest.Builder builder) {
        try {
            return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
