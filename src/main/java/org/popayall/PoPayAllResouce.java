package org.popayall;

import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.CookieParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;

@Path("/")
public class PoPayAllResouce {

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public Response hello(@CookieParam("session_id") String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return Response.seeOther(
                UriBuilder.fromPath("/auth/login").queryParam("reason", "login_required").build()
            ).build();
        }
        return Response.ok("Hello from Quarkus REST").build();
    }

    @GET
    @Path("/dashboard/credentials")
    @RolesAllowed("user")
    @Produces(MediaType.APPLICATION_JSON)
    public String credentials() {
        return "{\"access\":\"read-only\",\"status\":\"approved\"}";
    }
}