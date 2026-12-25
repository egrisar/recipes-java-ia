package com.egrisar.recettes.adminusers;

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
import com.egrisar.recettes.auth.CapturingMailSender;
import com.egrisar.recettes.auth.TestMailConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestMailConfig.class)
class AdminUsersApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    @Autowired
    private JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void lAdministrateurSuspendReactiveEtProgrammeLaSuppressionDUnCompte() throws IOException, InterruptedException {
        String email = "test-" + UUID.randomUUID() + "@exemple.test";
        String member = registerAndVerify(email);
        String memberId = extract(send("GET", "/api/v1/users/me", null, member).body(), "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
        String admin = registerAndVerify("test-" + UUID.randomUUID() + "@exemple.test");
        String adminEmail = jdbc.queryForObject("select email from users order by id desc limit 1", String.class);
        jdbc.update("update users set role = 'ADMIN' where email = ?", adminEmail);
        String adminId = extract(send("GET", "/api/v1/users/me", null, admin).body(), "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");

        assertThat(send("GET", "/api/v1/admin/users?q=" + email, null, member).statusCode()).isEqualTo(403);
        assertThat(send("GET", "/api/v1/admin/users?q=" + email, null, admin).body()).contains(memberId);

        assertThat(send("PUT", "/api/v1/admin/users/" + adminId + "/status", "{\"status\":\"DISABLED\"}", admin).statusCode())
                .isEqualTo(400);

        assertThat(send("PUT", "/api/v1/admin/users/" + memberId + "/status", "{\"status\":\"DISABLED\"}", admin).statusCode())
                .isEqualTo(204);
        HttpResponse<String> blocked = send("POST", "/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        assertThat(blocked.statusCode()).isEqualTo(403);
        assertThat(blocked.body()).contains("ACCOUNT_UNAVAILABLE");

        assertThat(send("PUT", "/api/v1/admin/users/" + memberId + "/status", "{\"status\":\"ACTIVE\"}", admin).statusCode())
                .isEqualTo(204);
        assertThat(send("POST", "/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null).statusCode())
                .isEqualTo(200);

        assertThat(send("DELETE", "/api/v1/admin/users/" + memberId, null, admin).statusCode()).isEqualTo(202);
        String status = jdbc.queryForObject("select status from users where public_id = ?::uuid", String.class, memberId);
        assertThat(status).isEqualTo("DELETION_PENDING");

        Integer traces = jdbc.queryForObject(
                "select count(*) from audit_logs where target_id = ?", Integer.class, memberId);
        assertThat(traces).isEqualTo(3);
    }

    private String registerAndVerify(String email) throws IOException, InterruptedException {
        send("POST", "/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        send("POST", "/api/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + mail.codeFor(email) + "\"}", null);
        HttpResponse<String> login = send("POST", "/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        return extract(login.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
    }

    private static String extract(String body, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(body);
        if (!matcher.find()) {
            throw new IllegalStateException("Motif absent : " + regex + " dans " + body);
        }
        return matcher.group(matcher.groupCount());
    }

    private HttpResponse<String> send(String method, String path, String json, String bearer)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        HttpRequest.BodyPublisher body = json == null
                ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json);
        builder.method(method, body);
        return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
