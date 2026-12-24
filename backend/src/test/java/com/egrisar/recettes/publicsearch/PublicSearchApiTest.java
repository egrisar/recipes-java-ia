package com.egrisar.recettes.publicsearch;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Random;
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
class PublicSearchApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void laRechercheParcoureUniquementLesRecettesPubliques() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String word = randomWord();
        String publicName = "Publique " + word;
        String privateName = "Privee " + word;
        String publicId = createRecipe(token, publicName);
        createRecipe(token, privateName);
        send("PUT", "/api/v1/recipes/" + publicId + "/visibility", "{\"visibility\":\"PUBLIC\"}", token);

        HttpResponse<String> response = send("GET",
                "/api/v1/community/recipes/search?q=" + URLEncoder.encode(word, StandardCharsets.UTF_8), null, null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(publicName).doesNotContain(privateName);
    }

    @Test
    void lesRecettesPubliquesApparaissentSurLeProfilDuMembre() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String pseudo = "chef" + randomWord().substring(3, 9);
        HttpResponse<String> profile = send("PUT", "/api/v1/users/me/profile",
                "{\"pseudo\":\"" + pseudo + "\"}", token);
        assertThat(profile.statusCode()).isEqualTo(200);

        String shown = "Affichee " + randomWord();
        String hidden = "Cachee " + randomWord();
        String shownId = createRecipe(token, shown);
        createRecipe(token, hidden);
        send("PUT", "/api/v1/recipes/" + shownId + "/visibility", "{\"visibility\":\"PUBLIC\"}", token);

        HttpResponse<String> list = send("GET", "/api/v1/profiles/" + pseudo + "/recipes", null, null);
        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(list.body()).contains(shown).doesNotContain(hidden);
    }

    @Test
    void unProfilInconnuRenvoie404() throws IOException, InterruptedException {
        assertThat(send("GET", "/api/v1/profiles/inexistant-" + randomWord() + "/recipes", null, null).statusCode())
                .isEqualTo(404);
    }

    private String createRecipe(String token, String name) throws IOException, InterruptedException {
        String categoryId = extract(send("GET", "/api/v1/categories", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Plats\"");
        String ingredientId = extract(send("GET", "/api/v1/ingredients?q=oeuf", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Oeuf\"");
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

    /** Mot aléatoire en lettres, pour isoler les recettes de chaque test. */
    private static String randomWord() {
        Random random = new Random();
        StringBuilder word = new StringBuilder("tok");
        for (int i = 0; i < 8; i++) {
            word.append((char) ('a' + random.nextInt(26)));
        }
        return word.toString();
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
