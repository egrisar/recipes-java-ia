package com.egrisar.recettes.carnet;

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
class CarnetApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void marquerUneRecettePreferéeLaFaitApparaitreDansMesPreferees() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String name = "Préférée " + UUID.randomUUID().toString().substring(0, 6);
        String id = idOf(send("POST", "/api/v1/recipes", recipeJson(name), token).body());

        assertThat(send("PUT", "/api/v1/recipes/" + id + "/preference", null, token).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/api/v1/recipes/preferred", null, token).body()).contains(name);

        assertThat(send("DELETE", "/api/v1/recipes/" + id + "/preference", null, token).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/api/v1/recipes/preferred", null, token).body()).doesNotContain(name);
    }

    @Test
    void lesPreferencesNeSontPasPartagees() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String other = registerAndVerify();
        String id = idOf(send("POST", "/api/v1/recipes", recipeJson("Privée " + UUID.randomUUID()), owner).body());

        assertThat(send("PUT", "/api/v1/recipes/" + id + "/preference", null, other).statusCode()).isEqualTo(404);
        assertThat(send("GET", "/api/v1/recipes/" + id + "/note", null, other).statusCode()).isEqualTo(404);
    }

    @Test
    void laNoteEstCreeeRemplaceeEtSupprimee() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String id = idOf(send("POST", "/api/v1/recipes", recipeJson("Notée " + UUID.randomUUID()), token).body());

        assertThat(send("GET", "/api/v1/recipes/" + id + "/note", null, token).statusCode()).isEqualTo(404);

        HttpResponse<String> created = send("PUT", "/api/v1/recipes/" + id + "/note", "{\"content\":\"Moins de sucre\"}", token);
        assertThat(created.statusCode()).isEqualTo(200);
        assertThat(created.body()).contains("Moins de sucre");

        HttpResponse<String> replaced = send("PUT", "/api/v1/recipes/" + id + "/note", "{\"content\":\"Cuire 5 min de plus\"}", token);
        assertThat(replaced.body()).contains("Cuire 5 min de plus").doesNotContain("Moins de sucre");

        assertThat(send("DELETE", "/api/v1/recipes/" + id + "/note", null, token).statusCode()).isEqualTo(204);
        assertThat(send("GET", "/api/v1/recipes/" + id + "/note", null, token).statusCode()).isEqualTo(404);
    }

    private String registerAndVerify() throws IOException, InterruptedException {
        String email = "test-" + UUID.randomUUID() + "@exemple.test";
        send("POST", "/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        send("POST", "/api/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + mail.codeFor(email) + "\"}", null);
        HttpResponse<String> login = send("POST", "/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        return extract(login.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
    }

    private String recipeJson(String name) throws IOException, InterruptedException {
        String categoryId = extract(send("GET", "/api/v1/categories", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Plats\"");
        String ingredientId = extract(send("GET", "/api/v1/ingredients?q=oeuf", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Oeuf\"");
        return "{\"name\":\"" + name + "\",\"servings\":2,\"difficulty\":\"EASY\",\"categoryIds\":[" + categoryId
                + "],\"ingredients\":[{\"ingredientId\":" + ingredientId + "}],\"steps\":[\"étape\"]}";
    }

    private static String idOf(String body) {
        return extract(body, "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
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
