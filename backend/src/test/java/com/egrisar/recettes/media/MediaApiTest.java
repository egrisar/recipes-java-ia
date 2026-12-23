package com.egrisar.recettes.media;

import static org.assertj.core.api.Assertions.assertThat;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;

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
class MediaApiTest extends AbstractIntegrationTest {

    private static final String PASSWORD = "mot-de-passe-long-1";
    private static final String BOUNDARY = "----recettes-test-boundary";

    @LocalServerPort
    private int port;

    @Autowired
    private CapturingMailSender mail;

    private final HttpClient http = HttpClient.newHttpClient();

    @Test
    void photoDeRecetteEstRedimensionneeEtReservéeAuProprietaire() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String recipeId = idOf(post("/api/v1/recipes", recipeJson(), token).body());

        assertThat(upload("PUT", "/api/v1/recipes/" + recipeId + "/photo", png(2000, 1000), "photo.png", token).statusCode())
                .isEqualTo(204);

        HttpResponse<byte[]> thumb = getBytes("/api/v1/recipes/" + recipeId + "/photo?size=thumb", token);
        assertThat(thumb.statusCode()).isEqualTo(200);
        assertThat(thumb.headers().firstValue("Content-Type").orElse("")).isEqualTo("image/jpeg");
        BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(thumb.body()));
        assertThat(image.getWidth()).isEqualTo(400);
        assertThat(image.getHeight()).isEqualTo(400);

        HttpResponse<byte[]> full = getBytes("/api/v1/recipes/" + recipeId + "/photo", token);
        BufferedImage fullImage = ImageIO.read(new java.io.ByteArrayInputStream(full.body()));
        assertThat(Math.max(fullImage.getWidth(), fullImage.getHeight())).isLessThanOrEqualTo(1600);

        String other = registerAndVerify();
        assertThat(getBytes("/api/v1/recipes/" + recipeId + "/photo", other).statusCode()).isEqualTo(404);
    }

    @Test
    void unFichierQuiNEstPasUneImageEstRefuse() throws IOException, InterruptedException {
        String token = registerAndVerify();
        String recipeId = idOf(post("/api/v1/recipes", recipeJson(), token).body());
        byte[] fake = "ceci n'est pas une image".getBytes();

        HttpResponse<String> response = upload("PUT", "/api/v1/recipes/" + recipeId + "/photo", fake, "x.jpg", token);
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"INVALID_IMAGE\"");
    }

    @Test
    void photoDeProfilNecessiteUnProfilEtExposeLaVignettePublique() throws IOException, InterruptedException {
        String token = registerAndVerify();
        assertThat(upload("PUT", "/api/v1/users/me/profile/photo", png(300, 300), "a.png", token).statusCode())
                .isEqualTo(409);

        String pseudo = "chef" + UUID.randomUUID().toString().substring(0, 8);
        HttpResponse<String> profile = send(HttpRequest.newBuilder(uri("/api/v1/users/me/profile"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .PUT(HttpRequest.BodyPublishers.ofString("{\"pseudo\":\"" + pseudo + "\",\"countryCode\":\"FR\"}")));
        assertThat(profile.statusCode()).isEqualTo(200);
        assertThat(profile.body()).contains("\"countryName\":\"France\"");

        assertThat(upload("PUT", "/api/v1/users/me/profile/photo", png(300, 300), "a.png", token).statusCode())
                .isEqualTo(204);
        assertThat(getBytes("/api/v1/profiles/" + pseudo + "/photo", null).statusCode()).isEqualTo(200);
    }

    @Test
    void lesPaysSontPublicsEtUnPaysInconnuEstRefuse() throws IOException, InterruptedException {
        HttpResponse<String> countries = send(HttpRequest.newBuilder(uri("/api/v1/countries")).GET());
        assertThat(countries.statusCode()).isEqualTo(200);
        assertThat(countries.body()).contains("\"code\":\"BE\"");

        String token = registerAndVerify();
        String pseudo = "chef" + UUID.randomUUID().toString().substring(0, 8);
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/v1/users/me/profile"))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + token)
                .PUT(HttpRequest.BodyPublishers.ofString("{\"pseudo\":\"" + pseudo + "\",\"countryCode\":\"ZZ\"}")));
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(response.body()).contains("\"code\":\"COUNTRY_UNAVAILABLE\"");
    }

    private static byte[] png(int width, int height) throws IOException {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                image.setRGB(x, y, 0xFFDB5461);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private HttpResponse<String> upload(String method, String path, byte[] content, String filename, String token)
            throws IOException, InterruptedException {
        String head = "--" + BOUNDARY + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + filename
                + "\"\r\nContent-Type: application/octet-stream\r\n\r\n";
        String tail = "\r\n--" + BOUNDARY + "--\r\n";
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(head.getBytes());
        body.write(content);
        body.write(tail.getBytes());
        HttpRequest request = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "multipart/form-data; boundary=" + BOUNDARY)
                .header("Authorization", "Bearer " + token)
                .method(method, HttpRequest.BodyPublishers.ofByteArray(body.toByteArray()))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<byte[]> getBytes(String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path)).GET();
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        try {
            return http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (IOException | InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private String registerAndVerify() {
        String email = "test-" + UUID.randomUUID() + "@exemple.test";
        post("/api/v1/auth/register", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}", null);
        post("/api/v1/auth/verify-email", "{\"email\":\"" + email + "\",\"code\":\"" + mail.codeFor(email) + "\"}", null);
        HttpResponse<String> login = post("/api/v1/auth/login",
                "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"client\":\"MOBILE\"}", null);
        Matcher matcher = Pattern.compile("\"accessToken\"\\s*:\\s*\"([^\"]+)\"").matcher(login.body());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private String recipeJson() {
        return "{\"name\":\"Recette photo\",\"servings\":2,\"difficulty\":\"EASY\",\"categoryIds\":[" + categoryId()
                + "],\"ingredients\":[{\"ingredientId\":" + ingredientId()
                + "}],\"steps\":[\"étape\"]}";
    }

    private long categoryId() {
        return Long.parseLong(extract(get("/api/v1/categories").body(), "\"id\":(\\d+),\"name\":\"Plats\""));
    }

    private long ingredientId() {
        return Long.parseLong(extract(get("/api/v1/ingredients?q=oeuf").body(), "\"id\":(\\d+),\"name\":\"Oeuf\""));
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

    private HttpResponse<String> get(String path) {
        return send(HttpRequest.newBuilder(uri(path)).GET());
    }

    private HttpResponse<String> post(String path, String json, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(uri(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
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
