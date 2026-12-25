package org.popayall.security;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import io.vertx.core.json.JsonObject;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class AuditTrail {

    private static final Logger log = Logger.getLogger("AUDIT");
    private final HttpClient client = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(3)).build();

    @Inject
    @ConfigProperty(name = "audit.peer-url")
    Optional<String> peerUrl;

    public void record(String type, String user, Map<String, Object> data) {
        String json = new JsonObject()
            .put("time", Instant.now().toString())
            .put("type", type)
            .put("user", user)
            .put("data", new JsonObject(data))
            .encode();
        log.info(json);

        peerUrl.ifPresent(url -> client.sendAsync(
                HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build(),
                HttpResponse.BodyHandlers.discarding())
            .whenComplete((res, err) -> {
                if (err != null || res.statusCode() >= 300) log.warn("Gagal kirim: " + json);
            }));
    }
}