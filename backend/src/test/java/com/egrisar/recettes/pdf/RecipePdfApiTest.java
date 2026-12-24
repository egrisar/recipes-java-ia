package com.egrisar.recettes.pdf;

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

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@Import(TestMailConfig.class)
class RecipePdfApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void lExportPdfContientLaRecetteSansLesNotes() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String name = "Gateau PDF " + UUID.randomUUID().toString().substring(0, 6);
        String id = idOf(send("POST", "/api/v1/recipes", recipeJson(name), token).body());
        send("PUT", "/api/v1/recipes/" + id + "/note", "{\"content\":\"NOTE-PRIVEE-A-NE-PAS-EXPORTER\"}", token);

        HttpResponse<byte[]> response = http.send(
                HttpRequest.newBuilder(uri("/api/v1/recipes/" + id + "/pdf"))
                        .header("Authorization", "Bearer " + token).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.headers().firstValue("Content-Type").orElse("")).contains("application/pdf");
        assertThat(new String(response.body(), 0, 4)).isEqualTo("%PDF");

        try (PDDocument document = Loader.loadPDF(response.body())) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains(name).contains("Ingrédients").contains("Étapes");
            assertThat(text).doesNotContain("NOTE-PRIVEE");
        }
    }

    @Test
    void uneRecetteDUnAutreMembreNEstPasExportee() throws IOException, InterruptedException {
        String owner = registerAndVerify();
        String other = registerAndVerify();
        String id = idOf(send("POST", "/api/v1/recipes", recipeJson("Privee PDF " + UUID.randomUUID()), owner).body());

        HttpResponse<byte[]> response = http.send(
                HttpRequest.newBuilder(uri("/api/v1/recipes/" + id + "/pdf"))
                        .header("Authorization", "Bearer " + other).GET().build(),
                HttpResponse.BodyHandlers.ofByteArray());
        assertThat(response.statusCode()).isEqualTo(404);
    }

    private String recipeJson(String name) throws IOException, InterruptedException {
        String categoryId = extract(send("GET", "/api/v1/categories", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Plats\"");
        String ingredientId = extract(send("GET", "/api/v1/ingredients?q=oeuf", null, null).body(),
                "\"id\":(\\d+),\"name\":\"Oeuf\"");
        return "{\"name\":\"" + name + "\",\"servings\":4,\"difficulty\":\"EASY\",\"preparationMinutes\":15,"
                + "\"categoryIds\":[" + categoryId + "],\"ingredients\":[{\"ingredientId\":" + ingredientId
                + ",\"quantity\":3}],\"steps\":[\"Battre les oeufs\",\"Cuire à feu doux\"]}";
    }

    private String registerAndVerify() throws IOException, InterruptedException {
        String email = "test-" + UUID.randomUUID() + "@exemple.test";
        send("POST", "/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        send("POST", "/api/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + mail.codeFor(email) + "\"}", null);
        HttpResponse<String> login = send("POST", "/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        return extract(login.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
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

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private HttpResponse<String> send(String method, String path, String json, String bearer)
            throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json");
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
