package com.egrisar.recettes.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.egrisar.recettes.AbstractIntegrationTest;
import com.egrisar.recettes.account.service.AccountService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestMailConfig.class)
class AccountRecoveryApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    @Autowired
    private AccountService accounts;

    @Autowired
    private JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void renvoiDuCodeRemplaceLeCodePrecedent() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
        String first = mail.codeFor(email);

        assertThat(post("/api/v1/auth/resend-verification", "{\"email\":\"" + email + "\"}").statusCode())
                .isEqualTo(202);
        String second = mail.codeFor(email);

        assertThat(post("/api/v1/auth/verify-email", verify(email, second)).statusCode()).isEqualTo(204);
        assertThat(first).isNotNull();
    }

    @Test
    void reinitialisationDuMotDePasseRevoqueLesSessions() {
        String email = uniqueEmail();
        registerAndVerify(email);
        String refresh = extract(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).body(), "refreshToken");

        assertThat(post("/api/v1/auth/forgot-password", "{\"email\":\"" + email + "\"}").statusCode()).isEqualTo(202);
        String token = tokenFrom(mail.resetLinkFor(email));

        String newPassword = "nouveau-mot-de-passe-2";
        assertThat(post("/api/v1/auth/reset-password",
                "{\"token\":\"" + token + "\",\"newPassword\":\"" + newPassword + "\"}").statusCode()).isEqualTo(204);

        assertThat(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).statusCode()).isEqualTo(401);
        assertThat(post("/api/v1/auth/login", login(email, newPassword, "MOBILE")).statusCode()).isEqualTo(200);
        assertThat(post("/api/v1/auth/refresh", "{\"refreshToken\":\"" + refresh + "\"}").statusCode()).isEqualTo(401);

        HttpResponse<String> reuse = post("/api/v1/auth/reset-password",
                "{\"token\":\"" + token + "\",\"newPassword\":\"" + newPassword + "\"}");
        assertThat(reuse.statusCode()).isEqualTo(400);
        assertThat(reuse.body()).contains("\"code\":\"INVALID_RESET_TOKEN\"");
    }

    @Test
    void profilePublicNecessiteUnCompteVerifie() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
        String access = extract(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).body(), "accessToken");

        HttpResponse<String> response = put("/api/v1/users/me/profile", access,
                "{\"pseudo\":\"" + pseudo() + "\",\"biography\":\"Cuisinière\"}");
        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).contains("\"code\":\"EMAIL_NOT_VERIFIED\"");
    }

    @Test
    void profilePublicCreeEtLisible() {
        String email = uniqueEmail();
        registerAndVerify(email);
        String access = extract(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).body(), "accessToken");
        String pseudo = pseudo();

        assertThat(put("/api/v1/users/me/profile", access,
                "{\"pseudo\":\"" + pseudo + "\",\"biography\":\"Cuisinière\"}").statusCode()).isEqualTo(200);

        HttpResponse<String> publicView = get("/api/v1/profiles/" + pseudo, null);
        assertThat(publicView.statusCode()).isEqualTo(200);
        assertThat(publicView.body()).contains("\"pseudo\":\"" + pseudo + "\"").doesNotContain(email);
    }

    @Test
    void pseudoDejaPrisRefuse() {
        String pseudo = pseudo();
        String first = uniqueEmail();
        registerAndVerify(first);
        String firstAccess = extract(post("/api/v1/auth/login", login(first, PASSWORD, "MOBILE")).body(), "accessToken");
        put("/api/v1/users/me/profile", firstAccess, "{\"pseudo\":\"" + pseudo + "\"}");

        String second = uniqueEmail();
        registerAndVerify(second);
        String secondAccess = extract(post("/api/v1/auth/login", login(second, PASSWORD, "MOBILE")).body(), "accessToken");
        HttpResponse<String> response = put("/api/v1/users/me/profile", secondAccess,
                "{\"pseudo\":\"" + pseudo.toUpperCase() + "\"}");
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.body()).contains("\"code\":\"PSEUDO_TAKEN\"");
    }

    @Test
    void suppressionDiffereeRestaurationPuisPurge() {
        String email = uniqueEmail();
        registerAndVerify(email);
        String access = extract(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).body(), "accessToken");

        HttpResponse<String> deletion = delete("/api/v1/users/me", access, "{\"password\":\"" + PASSWORD + "\"}");
        assertThat(deletion.statusCode()).isEqualTo(202);

        HttpResponse<String> blocked = post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE"));
        assertThat(blocked.statusCode()).isEqualTo(403);
        assertThat(blocked.body()).contains("\"code\":\"ACCOUNT_PENDING_DELETION\"");

        assertThat(post("/api/v1/auth/restore-account",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}").statusCode()).isEqualTo(204);
        assertThat(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).statusCode()).isEqualTo(200);

        // Nouvelle demande de suppression, puis purge après échéance.
        String freshAccess = extract(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).body(), "accessToken");
        delete("/api/v1/users/me", freshAccess, "{\"password\":\"" + PASSWORD + "\"}");
        Long userId = jdbc.queryForObject("select id from users where email = ?", Long.class, email);
        jdbc.update("update users set deletion_scheduled_for = now() - interval '1 day' where id = ?", userId);

        assertThat(accounts.purgeDueAccounts(Instant.now())).isGreaterThanOrEqualTo(1);
        String status = jdbc.queryForObject("select status from users where id = ?", String.class, userId);
        String storedEmail = jdbc.queryForObject("select email from users where id = ?", String.class, userId);
        assertThat(status).isEqualTo("DELETED");
        assertThat(storedEmail).doesNotContain(email);
    }

    @Test
    void suppressionRefuseLeMauvaisMotDePasse() {
        String email = uniqueEmail();
        registerAndVerify(email);
        String access = extract(post("/api/v1/auth/login", login(email, PASSWORD, "MOBILE")).body(), "accessToken");
        assertThat(delete("/api/v1/users/me", access, "{\"password\":\"mauvais-mot-de-passe\"}").statusCode())
                .isEqualTo(401);
    }

    private void registerAndVerify(String email) {
        post("/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
        post("/api/v1/auth/verify-email", verify(email, mail.codeFor(email)));
    }

    private static String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@exemple.test";
    }

    private static String pseudo() {
        return "chef" + UUID.randomUUID().toString().substring(0, 8);
    }

    private static String verify(String email, String code) {
        return "{\"email\":\"" + email + "\",\"code\":\"" + code + "\"}";
    }

    private static String login(String email, String password, String client) {
        return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\",\"client\":\"" + client + "\"}";
    }

    private static String tokenFrom(String link) {
        return link.substring(link.indexOf("token=") + "token=".length());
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

    private HttpResponse<String> put(String path, String bearer, String json) {
        return send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + bearer)
                .PUT(HttpRequest.BodyPublishers.ofString(json)));
    }

    private HttpResponse<String> delete(String path, String bearer, String json) {
        return send(HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + bearer)
                .method("DELETE", HttpRequest.BodyPublishers.ofString(json)));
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
