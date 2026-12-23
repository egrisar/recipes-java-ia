package com.egrisar.recettes.search;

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
class RecipeSearchApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void rechercheSansAccentsSurLeNom() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String word = randomWord();
        createRecipe(token, "Crème " + word, "EASY", 10, "Desserts", "Oeuf");

        String body = get("/api/v1/recipes/search?q=" + encode("CREME " + word.toUpperCase()), token).body();
        assertThat(body).contains("Crème " + word);
    }

    @Test
    void filtresDifficulteEtTempsDePreparation() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String word = randomWord();
        createRecipe(token, "Rapide " + word, "EASY", 10, "Plats", "Oeuf");
        createRecipe(token, "Longue " + word, "HARD", 90, "Plats", "Oeuf");

        String hard = get("/api/v1/recipes/search?q=" + word + "&difficulty=HARD", token).body();
        assertThat(hard).contains("Longue " + word).doesNotContain("Rapide " + word);

        String quick = get("/api/v1/recipes/search?q=" + word + "&maxPreparationMinutes=15", token).body();
        assertThat(quick).contains("Rapide " + word).doesNotContain("Longue " + word);
    }

    @Test
    void lesIngredientsDemandesDoiventTousEtreLa() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String word = randomWord();
        createRecipe(token, "Complete " + word, "EASY", 10, "Desserts", "Oeuf", "Sucre");
        createRecipe(token, "Partielle " + word, "EASY", 10, "Desserts", "Oeuf");

        String oeuf = ingredientId("Oeuf");
        String sucre = ingredientId("Sucre");
        String both = get("/api/v1/recipes/search?q=" + word + "&ingredientIds=" + oeuf + "&ingredientIds=" + sucre,
                token).body();
        assertThat(both).contains("Complete " + word).doesNotContain("Partielle " + word);
    }

    @Test
    void paginationEtTri() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String word = randomWord();
        createRecipe(token, "C " + word, "EASY", 10, "Desserts", "Oeuf");
        createRecipe(token, "A " + word, "EASY", 10, "Desserts", "Oeuf");
        createRecipe(token, "B " + word, "EASY", 10, "Desserts", "Oeuf");

        String page = get("/api/v1/recipes/search?q=" + word + "&sort=name&size=2&page=0", token).body();
        assertThat(page).contains("\"totalElements\":3").contains("\"totalPages\":2");
        assertThat(page.indexOf("A " + word)).isLessThan(page.indexOf("B " + word));
        assertThat(page).doesNotContain("C " + word);
    }

    @Test
    void lesRecettesDAutresMembresNeSontJamaisRenvoyees() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String other = registerAndVerify();
        String word = randomWord();
        createRecipe(owner, "Privee " + word, "EASY", 10, "Desserts", "Oeuf");

        assertThat(get("/api/v1/recipes/search?q=" + word, other).body()).doesNotContain("Privee " + word);
    }

    @Test
    void triInconnuEstRefuse() throws IOException, InterruptedException {
        String token = registerAndVerify();
        HttpResponse<String> response = get("/api/v1/recipes/search?sort=nimporte", token);
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"INVALID_SORT\"");
    }

    private void createRecipe(String token, String name, String difficulty, int preparation,
                              String categorySlug, String... ingredientNames)
            throws IOException, InterruptedException {
        String categoryId = extract(get("/api/v1/categories", null).body(),
                "\"id\":(\\d+),\"name\":\"" + categorySlugName(categorySlug) + "\"");
        StringBuilder lines = new StringBuilder();
        for (int i = 0; i < ingredientNames.length; i++) {
            lines.append(i > 0 ? "," : "").append("{\"ingredientId\":").append(ingredientId(ingredientNames[i])).append("}");
        }
        String json = "{\"name\":\"" + name + "\",\"servings\":2,\"difficulty\":\"" + difficulty
                + "\",\"preparationMinutes\":" + preparation + ",\"categoryIds\":[" + categoryId
                + "],\"ingredients\":[" + lines + "],\"steps\":[\"étape\"]}";
        HttpResponse<String> response = send("POST", "/api/v1/recipes", json, token);
        assertThat(response.statusCode()).isEqualTo(201);
    }

    private static String categorySlugName(String slug) {
        return "Plats".equals(slug) ? "Plats" : "Desserts";
    }

    private String ingredientId(String name) throws IOException, InterruptedException {
        return extract(get("/api/v1/ingredients?q=" + name, null).body(),
                "(?i)\"id\":(\\d+),\"name\":\"" + Pattern.quote(name) + "\"");
    }

    private String registerAndVerify() throws IOException, InterruptedException {
        String email = "test-" + UUID.randomUUID() + "@exemple.test";
        send("POST", "/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        send("POST", "/api/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + mail.codeFor(email) + "\"}", null);
        HttpResponse<String> login = send("POST", "/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        return extract(login.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
    }

    /** Mot aléatoire en lettres minuscules, pour isoler les recettes de chaque test. */
    private static String randomWord() {
        Random random = new Random();
        StringBuilder word = new StringBuilder("tok");
        for (int i = 0; i < 8; i++) {
            word.append((char) ('a' + random.nextInt(26)));
        }
        return word.toString();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String extract(String body, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(body);
        if (!matcher.find()) {
            throw new IllegalStateException("Motif absent : " + regex + " dans " + body);
        }
        return matcher.group(matcher.groupCount());
    }

    private HttpResponse<String> get(String path, String bearer) throws IOException, InterruptedException {
        return send("GET", path, null, bearer);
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
