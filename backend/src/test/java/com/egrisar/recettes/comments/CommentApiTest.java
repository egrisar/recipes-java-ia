package com.egrisar.recettes.comments;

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

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestMailConfig.class)
class CommentApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void unMembreVerifiePeutCommenterUneRecettePublique() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String member = registerAndVerify();
        String recipe = publicRecipe(owner);

        HttpResponse<String> created = send("POST", "/api/v1/community/recipes/" + recipe + "/comments",
                "{\"content\":\"Très bon !\"}", member);
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(send("GET", "/api/v1/community/recipes/" + recipe + "/comments", null, null).body())
                .contains("Très bon !");
    }

    @Test
    void commenterExigeUnCompteVerifieEtUneRecettePublique() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String recipe = publicRecipe(owner);

        String unverified = "test-" + UUID.randomUUID() + "@exemple.test";
        send("POST", "/api/v1/auth/register", "{\"email\":\"" + unverified + "\",\"password\":\"" + PASSWORD + "\"}", null);
        String token = login(unverified);
        assertThat(send("POST", "/api/v1/community/recipes/" + recipe + "/comments", "{\"content\":\"x\"}", token).statusCode())
                .isEqualTo(403);

        String privateRecipe = createRecipe(owner);
        assertThat(send("POST", "/api/v1/community/recipes/" + privateRecipe + "/comments", "{\"content\":\"x\"}",
                registerAndVerify()).statusCode()).isEqualTo(404);
    }

    @Test
    void lAuteurModifieEtSupprimeSonCommentaireMaisPasLesAutres() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String author = registerAndVerify();
        String other = registerAndVerify();
        String recipe = publicRecipe(owner);
        String comment = commentId(send("POST", "/api/v1/community/recipes/" + recipe + "/comments",
                "{\"content\":\"Avis\"}", author).body());

        assertThat(send("PUT", "/api/v1/community/comments/" + comment, "{\"content\":\"Avis modifié\"}", other).statusCode())
                .isEqualTo(404);
        assertThat(send("PUT", "/api/v1/community/comments/" + comment, "{\"content\":\"Avis modifié\"}", author).body())
                .contains("Avis modifié");
        assertThat(send("DELETE", "/api/v1/community/comments/" + comment, null, author).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/api/v1/community/recipes/" + recipe + "/comments", null, null).body())
                .doesNotContain("Avis modifié");
    }

    @Test
    void lePropMasqueEtReaffichePourSesRecettesSeulement() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String author = registerAndVerify();
        String recipe = publicRecipe(owner);
        String comment = commentId(send("POST", "/api/v1/community/recipes/" + recipe + "/comments",
                "{\"content\":\"A masquer\"}", author).body());

        assertThat(send("PUT", "/api/v1/community/comments/" + comment + "/hidden", "{\"hidden\":true}", author).statusCode())
                .isEqualTo(404);
        assertThat(send("PUT", "/api/v1/community/comments/" + comment + "/hidden", "{\"hidden\":true}", owner).statusCode())
                .isEqualTo(204);
        assertThat(send("GET", "/api/v1/community/recipes/" + recipe + "/comments", null, null).body())
                .doesNotContain("A masquer");
        assertThat(send("PUT", "/api/v1/community/comments/" + comment + "/hidden", "{\"hidden\":false}", owner).statusCode())
                .isEqualTo(204);
        assertThat(send("GET", "/api/v1/community/recipes/" + recipe + "/comments", null, null).body())
                .contains("A masquer");
    }

    @Test
    void unSignalementParMembreEstUniqueEtLAuteurNePeutPasSeSignaler() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String author = registerAndVerify();
        String reporter = registerAndVerify();
        String recipe = publicRecipe(owner);
        String comment = commentId(send("POST", "/api/v1/community/recipes/" + recipe + "/comments",
                "{\"content\":\"Signalable\"}", author).body());

        assertThat(send("POST", "/api/v1/community/comments/" + comment + "/reports", "{\"reason\":\"SPAM\"}", author).statusCode())
                .isEqualTo(400);
        assertThat(send("POST", "/api/v1/community/comments/" + comment + "/reports", "{\"reason\":\"SPAM\"}", reporter).statusCode())
                .isEqualTo(204);
        HttpResponse<String> again = send("POST", "/api/v1/community/comments/" + comment + "/reports",
                "{\"reason\":\"OFFENSIVE\"}", reporter);
        assertThat(again.statusCode()).isEqualTo(409);
        assertThat(again.body()).contains("ALREADY_REPORTED");
    }

    @Test
    void chaqueCommentaireIndiqueSiCEstLeMienOuSiJeSuisLeProprietaire() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String author = registerAndVerify();
        String other = registerAndVerify();
        String recipe = publicRecipe(owner);
        send("POST", "/api/v1/community/recipes/" + recipe + "/comments", "{\"content\":\"Indicatif\"}", author);

        assertThat(send("GET", "/api/v1/community/recipes/" + recipe + "/comments", null, author).body())
                .contains("\"mine\":true").contains("\"hideable\":false");
        assertThat(send("GET", "/api/v1/community/recipes/" + recipe + "/comments", null, other).body())
                .contains("\"mine\":false");
        assertThat(send("GET", "/api/v1/community/recipes/" + recipe + "/comments", null, owner).body())
                .contains("\"hideable\":true");
    }

    private String publicRecipe(String token) throws IOException, InterruptedException {
        String id = createRecipe(token);
        send("PUT", "/api/v1/recipes/" + id + "/visibility", "{\"visibility\":\"PUBLIC\"}", token);
        return id;
    }

    private String createRecipe(String token) throws IOException, InterruptedException {
        String categoryId = extract(send("GET", "/api/v1/categories", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Plats\"");
        String ingredientId = extract(send("GET", "/api/v1/ingredients?q=oeuf", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Oeuf\"");
        String json = "{\"name\":\"Commentee " + UUID.randomUUID().toString().substring(0, 6)
                + "\",\"servings\":2,\"difficulty\":\"EASY\",\"categoryIds\":[" + categoryId
                + "],\"ingredients\":[{\"ingredientId\":" + ingredientId + "}],\"steps\":[\"étape\"]}";
        return extract(send("POST", "/api/v1/recipes", json, token).body(), "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
    }

    private static String commentId(String body) {
        return extract(body, "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
    }

    private String registerAndVerify() throws IOException, InterruptedException {
        String email = "test-" + UUID.randomUUID() + "@exemple.test";
        send("POST", "/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        send("POST", "/api/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + mail.codeFor(email) + "\"}", null);
        return login(email);
    }

    private String login(String email) throws IOException, InterruptedException {
        HttpResponse<String> response = send("POST", "/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        return extract(response.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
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
