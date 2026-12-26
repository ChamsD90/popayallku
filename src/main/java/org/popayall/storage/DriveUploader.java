package org.popayall.storage;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Set;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import io.vertx.core.json.DecodeException;
import io.vertx.core.json.JsonObject;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class DriveUploader {

    private static final Logger LOG = Logger.getLogger(DriveUploader.class);
    private static final Set<Integer> REDIRECT_CODES = Set.of(301, 302, 303, 307, 308);

    @ConfigProperty(name = "drive.script.url")
    String url;

    @ConfigProperty(name = "drive.script.secret")
    String secret;

    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public String upload(String fileName, byte[] png) throws IOException, InterruptedException {
        byte[] payload = new JsonObject()
                .put("secret", secret)
                .put("action", "upload")
                .put("name", fileName)
                .put("mimeType", "image/png")
                .put("data", Base64.getEncoder().encodeToString(png))
                .encode()
                .getBytes(StandardCharsets.UTF_8);

        HttpResponse<String> response = postAppsScript(URI.create(url), payload);
        String body = response.body() == null ? "" : response.body();

        try {
            JsonObject result = new JsonObject(body);
            if (!result.getBoolean("ok", false)) {
                throw new IOException("Upload ke Drive ditolak: "
                        + result.getString("error", "cek SECRET"));
            }
            return result.getString("id");
        } catch (DecodeException e) {
            String snippet = body.substring(0, Math.min(body.length(), 400)).replaceAll("\\s+", " ");
            LOG.errorf("Apps Script non-JSON (status=%d, uri=%s): %s",
                    response.statusCode(), response.uri(), snippet);
            throw new IOException(
                    "Respons Apps Script bukan JSON (HTTP " + response.statusCode() + "), cek URL dan deployment",
                    e);
        }
    }

    private HttpResponse<String> postAppsScript(URI currentUri, byte[] payload)
            throws IOException, InterruptedException {
        for (int hop = 0; hop < 5; hop++) {
            HttpRequest request = HttpRequest.newBuilder(currentUri)
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "text/plain; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofByteArray(payload))
                    .build();

            HttpResponse<String> resp = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (!REDIRECT_CODES.contains(resp.statusCode())) {
                return resp;
            }

            String location = resp.headers().firstValue("Location").orElse(null);
            if (location == null || location.isBlank()) {
                return resp;
            }

            URI nextUri = currentUri.resolve(location);
            if (resp.statusCode() == 302 || resp.statusCode() == 303
                    || "GET".equalsIgnoreCase(resp.headers().firstValue("X-Redirect-Method").orElse(""))) {
                HttpRequest getReq = HttpRequest.newBuilder(nextUri)
                        .timeout(Duration.ofSeconds(60))
                        .GET()
                        .build();
                return http.send(getReq, HttpResponse.BodyHandlers.ofString());
            }

            currentUri = nextUri;
        }
        throw new IOException("Terlalu banyak redirect dari Apps Script");
    }
}