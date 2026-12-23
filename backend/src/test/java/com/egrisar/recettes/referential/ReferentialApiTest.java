package com.egrisar.recettes.referential;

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
class ReferentialApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void categoriesSontPubliques() {
        HttpResponse<String> response = get("/api/v1/categories", null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"name\":\"Desserts\"").contains("\"slug\":\"desserts\"");
    }

    @Test
    void recherchePubliqueNeRenvoieQueLesIngredientsApprouves() {
        HttpResponse<String> response = get("/api/v1/ingredients?q=OEU", null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"name\":\"Oeuf\"").contains("\"status\":\"APPROVED\"");
    }

    @Test
    void proposerUnIngredientExigeUnCompteVerifie() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
        String token = login(email);

        HttpResponse<String> response = post("/api/v1/ingredients", "{\"name\":\"Miel de lavande\"}", token);
        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).contains("\"code\":\"EMAIL_NOT_VERIFIED\"");
    }

    @Test
    void ingredientEnAttenteNEstVisibleQueParSonCreateur() {
        String author = registerAndVerify();
        String other = registerAndVerify();
        String name = "Miel de lavande " + UUID.randomUUID().toString().substring(0, 6);

        HttpResponse<String> created = post("/api/v1/ingredients", "{\"name\":\"" + name + "\"}", author);
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"status\":\"PENDING\"");

        String query = "?q=" + name.substring(0, 12).replace(" ", "%20");
        assertThat(get("/api/v1/ingredients" + query, null).body()).doesNotContain(name);
        assertThat(get("/api/v1/ingredients" + query, other).body()).doesNotContain(name);
        assertThat(get("/api/v1/ingredients" + query, author).body()).contains(name);
    }

    @Test
    void doublonApprouveRenvoieLExistantSansCreer() {
        String token = registerAndVerify();
        HttpResponse<String> response = post("/api/v1/ingredients", "{\"name\":\"oeuf\"}", token);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"name\":\"Oeuf\"").contains("\"status\":\"APPROVED\"");
    }

    @Test
    void doublonEnAttenteDUnAutreMembreEstRefuse() {
        String first = registerAndVerify();
        String second = registerAndVerify();
        String name = "Piment d'Espelette " + UUID.randomUUID().toString().substring(0, 6);

        assertThat(post("/api/v1/ingredients", "{\"name\":\"" + name + "\"}", first).statusCode()).isEqualTo(201);

        HttpResponse<String> duplicate = post("/api/v1/ingredients", "{\"name\":\"" + name.toUpperCase() + "\"}", second);
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(duplicate.body()).contains("\"code\":\"REFERENCE_ALREADY_EXISTS\"");
    }

    @Test
    void unitesProposeesEtVisiblesSelonLeCreateur() {
        String author = registerAndVerify();
        String other = registerAndVerify();
        String name = "Pot " + UUID.randomUUID().toString().substring(0, 6);

        HttpResponse<String> created = post("/api/v1/units", "{\"name\":\"" + name + "\",\"symbol\":\"pot\"}", author);
        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"symbol\":\"pot\"").contains("\"status\":\"PENDING\"");

        assertThat(get("/api/v1/units", null).body()).doesNotContain(name);
        assertThat(get("/api/v1/units", other).body()).doesNotContain(name);
        assertThat(get("/api/v1/units", author).body()).contains(name);
    }

    @Test
    void lectureDesUnitesSeedeesEstPublique() {
        HttpResponse<String> response = get("/api/v1/units", null);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"symbol\":\"kg\"").contains("\"symbol\":\"c. à café\"");
    }

    private String registerAndVerify() {
        String email = uniqueEmail();
        post("/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
        post("/api/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + mail.codeFor(email) + "\"}");
        return login(email);
    }

    private String login(String email) {
        HttpResponse<String> response = post("/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        Matcher matcher = Pattern.compile("\"accessToken\"\\s*:\\s*\"([^\"]+)\"").matcher(response.body());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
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

    private HttpResponse<String> post(String path, String json) {
        return post(path, json, null);
    }

    private HttpResponse<String> post(String path, String json, String bearer) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (bearer != null) {
            builder.header("Authorization", "Bearer " + bearer);
        }
        return send(builder);
    }

    private HttpResponse<String> send(HttpRequest.Builder builder) {
        try {
            return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }
}
