package com.egrisar.recettes.sync;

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
class SyncApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void lInstantaneContientMesRecettesEtMesFavorisPublics() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String member = registerAndVerify();
        String privateName = "Sync privee " + UUID.randomUUID().toString().substring(0, 6);
        String publicName = "Sync publique " + UUID.randomUUID().toString().substring(0, 6);
        createRecipe(owner, privateName);
        String published = createRecipe(owner, publicName);
        send("PUT", "/api/v1/recipes/" + published + "/visibility", "{\"visibility\":\"PUBLIC\"}", owner);
        send("PUT", "/api/v1/community/recipes/" + published + "/favorite", null, member);

        String ownerSnapshot = send("GET", "/api/v1/sync/snapshot", null, owner).body();
        assertThat(ownerSnapshot).contains(privateName).contains(publicName);

        String memberSnapshot = send("GET", "/api/v1/sync/snapshot", null, member).body();
        assertThat(memberSnapshot).contains(publicName).doesNotContain(privateName);

        send("DELETE", "/api/v1/community/recipes/" + published + "/favorite", null, member);
        assertThat(send("GET", "/api/v1/sync/snapshot", null, member).body()).doesNotContain(publicName);
    }

    private String createRecipe(String token, String name) throws IOException, InterruptedException {
        String categoryId = extract(send("GET", "/api/v1/categories", null, null).body(), "\"id\":(\\d+),\"name\":\"Plats\"");
        String ingredientId = extract(send("GET", "/api/v1/ingredients?q=oeuf", null, null).body(), "\"id\":(\\d+),\"name\":\"Oeuf\"");
        String json = "{\"name\":\"" + name + "\",\"servings\":2,\"difficulty\":\"EASY\",\"categoryIds\":[" + categoryId
                + "],\"ingredients\":[{\"ingredientId\":" + ingredientId + "}],\"steps\":[\"étape\"]}";
        return extract(send("POST", "/api/v1/recipes", json, token).body(), "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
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
