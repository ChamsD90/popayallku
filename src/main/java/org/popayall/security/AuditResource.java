package org.popayall.security;

import java.util.Map;

import org.popayall.auth.AuthFilter;

import io.vertx.core.json.JsonObject;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;

@Path("/audit/events")
public class AuditResource {

    @Inject AuditTrail audit;

    @POST
    @Consumes(MediaType.TEXT_PLAIN)
    public void receive(String body, @Context ContainerRequestContext ctx) {
        if (body == null || body.length() > 2000) return;
        try {
            JsonObject e = new JsonObject(body);
            audit.record("ui_event", (String) ctx.getProperty(AuthFilter.USER_PROPERTY), Map.of(
                "event", e.getString("event", ""),
                "page", e.getString("page", ""),
                "target", e.getString("target", "")));
        } catch (RuntimeException ignored) {
            // input tidak valid
        }
    }
}