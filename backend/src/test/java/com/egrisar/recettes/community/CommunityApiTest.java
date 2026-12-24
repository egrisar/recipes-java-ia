package com.egrisar.recettes.community;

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
class CommunityApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void uneRecettePriveeNEstPasLisibleSansCompte() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String id = createRecipe(owner);
        assertThat(send("GET", "/api/v1/community/recipes/" + id, null, null).statusCode()).isEqualTo(404);
        assertThat(send("GET", "/api/v1/recipes/" + id, null, owner).statusCode()).isEqualTo(200);
    }

    @Test
    void publierExigeUnCompteVerifie() throws IOException, InterruptedException {
        String email = "test-" + UUID.randomUUID() + "@exemple.test";
        send("POST", "/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        String token = login(email);
        String id = createRecipe(token);

        HttpResponse<String> response = send("PUT", "/api/v1/recipes/" + id + "/visibility",
                "{\"visibility\":\"PUBLIC\"}", token);
        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).contains("\"code\":\"EMAIL_NOT_VERIFIED\"");
    }

    @Test
    void publierPuisDepublierRendLaRecetteVisibleOuNon() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String id = createRecipe(owner);

        assertThat(send("PUT", "/api/v1/recipes/" + id + "/visibility", "{\"visibility\":\"PUBLIC\"}", owner).statusCode())
                .isEqualTo(204);
        HttpResponse<String> public1 = send("GET", "/api/v1/community/recipes/" + id, null, null);
        assertThat(public1.statusCode()).isEqualTo(200);
        assertThat(public1.body()).contains("\"visibility\":\"PUBLIC\"");

        assertThat(send("PUT", "/api/v1/recipes/" + id + "/visibility", "{\"visibility\":\"PRIVATE\"}", owner).statusCode())
                .isEqualTo(204);
        assertThat(send("GET", "/api/v1/community/recipes/" + id, null, null).statusCode()).isEqualTo(404);
    }

    @Test
    void uneRecetteNonRepertorieeNEstLisibleQUeParUnMembreVerifie() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String member = registerAndVerify();
        String id = createRecipe(owner);
        send("PUT", "/api/v1/recipes/" + id + "/visibility", "{\"visibility\":\"UNLISTED\"}", owner);

        assertThat(send("GET", "/api/v1/community/recipes/" + id, null, null).statusCode()).isEqualTo(404);
        assertThat(send("GET", "/api/v1/community/recipes/" + id, null, member).statusCode()).isEqualTo(200);
    }

    @Test
    void lAutreMembreNePeutPasChangerLaVisibilite() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String other = registerAndVerify();
        String id = createRecipe(owner);

        assertThat(send("PUT", "/api/v1/recipes/" + id + "/visibility", "{\"visibility\":\"PUBLIC\"}", other).statusCode())
                .isEqualTo(404);
    }

    private String createRecipe(String token) throws IOException, InterruptedException {
        String categoryId = extract(send("GET", "/api/v1/categories", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Plats\"");
        String ingredientId = extract(send("GET", "/api/v1/ingredients?q=oeuf", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Oeuf\"");
        String json = "{\"name\":\"Publiee " + UUID.randomUUID().toString().substring(0, 6)
                + "\",\"servings\":2,\"difficulty\":\"EASY\",\"categoryIds\":[" + categoryId
                + "],\"ingredients\":[{\"ingredientId\":" + ingredientId + "}],\"steps\":[\"étape\"]}";
        return extract(send("POST", "/api/v1/recipes", json, token).body(),
                "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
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
