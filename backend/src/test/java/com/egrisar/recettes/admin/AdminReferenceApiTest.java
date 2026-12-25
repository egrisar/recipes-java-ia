package com.egrisar.recettes.admin;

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
class AdminReferenceApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    @Autowired
    private JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void seulUnAdministrateurValideLesReferentiels() throws IOException, InterruptedException {
        String member = registerAndVerify();
        String name = "Ingredient admin " + UUID.randomUUID().toString().substring(0, 6);
        String id = extract(send("POST", "/api/v1/ingredients", "{\"name\":\"" + name + "\"}", member).body(),
                "\"id\":(\\d+)");

        HttpResponse<String> refused = send("GET", "/api/v1/admin/references/pending", null, member);
        assertThat(refused.statusCode()).isEqualTo(403);
        assertThat(refused.body()).contains("ADMIN_REQUIRED");

        String adminToken = registerAndVerify();
        // Le dernier compte créé est celui de l'administrateur : on lui accorde le rôle directement en base.
        String adminEmail = jdbc.queryForObject("select email from users order by id desc limit 1", String.class);
        jdbc.update("update users set role = 'ADMIN' where email = ?", adminEmail);

        HttpResponse<String> pending = send("GET", "/api/v1/admin/references/pending", null, adminToken);
        assertThat(pending.statusCode()).isEqualTo(200);
        assertThat(pending.body()).contains(name);

        assertThat(send("PUT", "/api/v1/admin/ingredients/" + id + "/decision", "{\"decision\":\"APPROVED\"}", adminToken)
                .statusCode()).isEqualTo(204);
        assertThat(send("GET", "/api/v1/ingredients?q=" + java.net.URLEncoder.encode(name, java.nio.charset.StandardCharsets.UTF_8), null, null).body()).contains("\"status\":\"APPROVED\"");

        Integer traces = jdbc.queryForObject(
                "select count(*) from audit_logs where action = 'REFERENCE_APPROVED' and target_id = ?", Integer.class, id);
        assertThat(traces).isEqualTo(1);
    }

    private String registerAndVerify() throws IOException, InterruptedException {
        String email = "test-" + UUID.randomUUID() + "@exemple.test";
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
