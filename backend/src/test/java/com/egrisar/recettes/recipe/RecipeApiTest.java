package com.egrisar.recettes.recipe;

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
class RecipeApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void creerUneRecetteEnPrivé() {
        String token = registerAndVerify();
        HttpResponse<String> response = post("/api/v1/recipes", recipeJson("Gâteau au chocolat", "oeuf", "mélanger", "cuire"), token);

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).contains("\"visibility\":\"PRIVATE\"").contains("\"name\":\"Gâteau au chocolat\"");
        assertThat(response.body()).contains("\"name\":\"Desserts\"").contains("\"ingredientName\":\"Oeuf\"");
        assertThat(response.body()).contains("\"steps\":[\"mélanger\",\"cuire\"]");
        assertThat(response.headers().firstValue("Location").orElse("")).startsWith("/api/v1/recipes/");
    }

    @Test
    void unMembreNonVerifiePeutCreerUneRecettePrivee() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        String token = login(email);
        assertThat(post("/api/v1/recipes", recipeJson("Soupe", "tomate", "chauffer"), token).statusCode()).isEqualTo(201);
    }

    @Test
    void lesRecettesDUnAutreMembreSontIntrouvables() {
        String owner = registerAndVerify();
        String other = registerAndVerify();
        String id = idOf(post("/api/v1/recipes", recipeJson("Secrète", "oeuf", "battre"), owner).body());

        HttpResponse<String> response = get("/api/v1/recipes/" + id, other);
        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("\"code\":\"RECIPE_NOT_FOUND\"");
        assertThat(get("/api/v1/recipes/mine", other).body()).doesNotContain("Secrète");
        assertThat(get("/api/v1/recipes/mine", owner).body()).contains("Secrète");
    }

    @Test
    void modifierRemplaceLesEtapesDansLOrdre() {
        String token = registerAndVerify();
        String id = idOf(post("/api/v1/recipes", recipeJson("Crêpes", "oeuf", "un", "deux"), token).body());

        HttpResponse<String> updated = put("/api/v1/recipes/" + id, recipeJson("Crêpes", "oeuf", "trois", "quatre", "cinq"), token);
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(updated.body()).contains("\"steps\":[\"trois\",\"quatre\",\"cinq\"]");

        String reread = get("/api/v1/recipes/" + id, token).body();
        assertThat(reread).contains("\"steps\":[\"trois\",\"quatre\",\"cinq\"]").doesNotContain("\"un\"");
    }

    @Test
    void supprimerUneRecetteLaRendIntrouvable() {
        String token = registerAndVerify();
        String id = idOf(post("/api/v1/recipes", recipeJson("Temporaire", "oeuf", "étape"), token).body());

        assertThat(delete("/api/v1/recipes/" + id, token).statusCode()).isEqualTo(204);
        assertThat(get("/api/v1/recipes/" + id, token).statusCode()).isEqualTo(404);
    }

    @Test
    void sansCategorieLaRequeteEstRefusee() {
        String token = registerAndVerify();
        String json = "{\"name\":\"Sans catégorie\",\"servings\":2,\"difficulty\":\"EASY\",\"categoryIds\":[],"
                + "\"ingredients\":[{\"ingredientId\":" + ingredientId("oeuf") + "}],\"steps\":[\"étape\"]}";
        HttpResponse<String> response = post("/api/v1/recipes", json, token);
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"VALIDATION_FAILED\"");
    }

    @Test
    void unIngredientEnAttenteDUnAutreMembreEstRefuse() {
        String author = registerAndVerify();
        String other = registerAndVerify();
        String name = "Épice secrète " + UUID.randomUUID().toString().substring(0, 6);
        String ingredientId = extractFirst(post("/api/v1/ingredients", "{\"name\":\"" + name + "\"}", author).body(),
                "\"id\"\\s*:\\s*(\\d+)");

        String json = "{\"name\":\"Plat\",\"servings\":2,\"difficulty\":\"EASY\",\"categoryIds\":[" + categoryId("plats")
                + "],\"ingredients\":[{\"ingredientId\":" + ingredientId + "}],\"steps\":[\"étape\"]}";
        HttpResponse<String> response = post("/api/v1/recipes", json, other);
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"INGREDIENT_UNAVAILABLE\"");
    }

    @Test
    void lIdentifiantMalFormeRenvoieUneRecetteIntrouvable() {
        String token = registerAndVerify();
        HttpResponse<String> response = get("/api/v1/recipes/pas-un-uuid", token);
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void creationSansConnexionEstRefusee() {
        assertThat(post("/api/v1/recipes", recipeJson("Anonyme", "oeuf", "étape"), null).statusCode()).isEqualTo(401);
    }

    private String recipeJson(String name, String ingredientName, String... steps) {
        StringBuilder stepList = new StringBuilder();
        for (int i = 0; i < steps.length; i++) {
            stepList.append(i > 0 ? "," : "").append("\"").append(steps[i]).append("\"");
        }
        return "{\"name\":\"" + name + "\",\"description\":\"Test\",\"servings\":4,\"difficulty\":\"EASY\","
                + "\"preparationMinutes\":15,\"cookingMinutes\":30,\"restingMinutes\":0,"
                + "\"categoryIds\":[" + categoryId("desserts") + "],"
                + "\"ingredients\":[{\"ingredientId\":" + ingredientId(ingredientName)
                + ",\"quantity\":2,\"unitId\":" + unitId("pièce") + ",\"note\":null}],"
                + "\"steps\":[" + stepList + "]}";
    }

    private long categoryId(String slug) {
        return Long.parseLong(extractFirst(get("/api/v1/categories", null).body(),
                "\"id\":(\\d+),\"name\":\"[^\"]*\",\"slug\":\"" + slug + "\""));
    }

    /** Nom exact, casse ignorée : « oeuf » trouve « Oeuf », sans renvoyer « Boeuf haché ». */
    private long ingredientId(String name) {
        return Long.parseLong(extractFirst(get("/api/v1/ingredients?q=" + name, null).body(),
                "(?i)\"id\":(\\d+),\"name\":\"" + Pattern.quote(name) + "\""));
    }

    private long unitId(String name) {
        return Long.parseLong(extractFirst(get("/api/v1/units", null).body(),
                "\"id\":(\\d+),\"name\":\"" + name + "\""));
    }

    private String registerAndVerify() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        post("/api/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + mail.codeFor(email) + "\"}", null);
        return login(email);
    }

    private String login(String email) {
        HttpResponse<String> response = post("/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        return extractFirst(response.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
    }

    private static String idOf(String body) {
        return extractFirst(body, "\"id\"\\s*:\\s*\"([0-9a-f-]{36})\"");
    }

    private static String extractFirst(String body, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(body);
        if (!matcher.find()) {
            throw new IllegalStateException("Motif absent : " + regex + " dans " + body);
        }
        return matcher.group(matcher.groupCount());
    }

    private static String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@exemple.test";
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private HttpResponse<String> get(String path, String bearer) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).GET();
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        return send(builder);
    }

    private HttpResponse<String> post(String path, String json, String bearer) {
        return send(withBody(HttpRequest.newBuilder(uri(path)).POST(HttpRequest.BodyPublishers.ofString(json)), bearer));
    }

    private HttpResponse<String> put(String path, String json, String bearer) {
        return send(withBody(HttpRequest.newBuilder(uri(path)).PUT(HttpRequest.BodyPublishers.ofString(json)), bearer));
    }

    private HttpResponse<String> delete(String path, String bearer) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).DELETE();
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        return send(builder);
    }

    private static HttpRequest.Builder withBody(HttpRequest.Builder builder, String bearer) {
        builder.header("Content-Type", "application/json");
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        return builder;
    }

    private HttpResponse<String> send(HttpRequest.Builder builder) {
        try {
            return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
