package com.egrisar.recettes.moderation;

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
class ModerationApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    @Autowired
    private JdbcTemplate jdbc;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void lAdministrateurMasqueUnCommentaireSignaleEtRetireUneRecettePublique() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String author = registerAndVerify();
        String reporter = registerAndVerify();
        String admin = registerAndVerify();
        String adminEmail = jdbc.queryForObject("select email from users order by id desc limit 1", String.class);
        jdbc.update("update users set role = 'ADMIN' where email = ?", adminEmail);

        String recipe = publicRecipe(owner);
        String comment = extract(send("POST", "/api/v1/community/recipes/" + recipe + "/comments",
                "{\"content\":\"Commentaire a moderer\"}", author).body(), "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
        send("POST", "/api/v1/community/comments/" + comment + "/reports", "{\"reason\":\"OFFENSIVE\"}", reporter);

        assertThat(send("GET", "/api/v1/admin/moderation/reports", null, owner).statusCode()).isEqualTo(403);
        assertThat(send("GET", "/api/v1/admin/moderation/reports", null, admin).body()).contains(comment).contains("OFFENSIVE");

        assertThat(send("PUT", "/api/v1/admin/comments/" + comment + "/decision", "{\"status\":\"HIDDEN_BY_ADMIN\"}", admin)
                .statusCode()).isEqualTo(204);
        assertThat(send("GET", "/api/v1/community/recipes/" + recipe + "/comments", null, null).body())
                .doesNotContain("Commentaire a moderer");
        // Le propriétaire ne peut pas réafficher un commentaire masqué par l'administrateur.
        assertThat(send("PUT", "/api/v1/community/comments/" + comment + "/hidden", "{\"hidden\":false}", owner).statusCode())
                .isEqualTo(404);

        assertThat(send("PUT", "/api/v1/admin/recipes/" + recipe + "/unpublish", null, admin).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/api/v1/community/recipes/" + recipe, null, null).statusCode()).isEqualTo(404);

        Integer traces = jdbc.queryForObject("select count(*) from audit_logs where target_id in (?, ?)", Integer.class,
                comment, recipe);
        assertThat(traces).isEqualTo(2);
    }

    private String publicRecipe(String token) throws IOException, InterruptedException {
        String categoryId = extract(send("GET", "/api/v1/categories", null, null).body(), "\"id\":(\\d+),\"name\":\"Plats\"");
        String ingredientId = extract(send("GET", "/api/v1/ingredients?q=oeuf", null, null).body(), "\"id\":(\\d+),\"name\":\"Oeuf\"");
        String json = "{\"name\":\"Moderee " + UUID.randomUUID().toString().substring(0, 6)
                + "\",\"servings\":2,\"difficulty\":\"EASY\",\"categoryIds\":[" + categoryId
                + "],\"ingredients\":[{\"ingredientId\":" + ingredientId + "}],\"steps\":[\"étape\"]}";
        String id = extract(send("POST", "/api/v1/recipes", json, token).body(), "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
        send("PUT", "/api/v1/recipes/" + id + "/visibility", "{\"visibility\":\"PUBLIC\"}", token);
        return id;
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
