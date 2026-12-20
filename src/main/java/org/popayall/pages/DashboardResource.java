package org.popayall.pages;

import java.util.List;

import org.popayall.auth.AuthFilter;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;

@Path("/dashboard")
public class DashboardResource {

    @CheckedTemplate
    static class Templates {
        static native TemplateInstance index(UserView user, CredentialView credential, List<AccessLogEntry> accessLog);
    }

    // Akses dijaga oleh AuthFilter (cookie SESSION), bukan @RolesAllowed.
    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance dashboard(@Context ContainerRequestContext ctx) {
        String username = (String) ctx.getProperty(AuthFilter.USER_PROPERTY);

        UserView user = new UserView(username != null ? username : "Guest");
        CredentialView credential = new CredentialView(maskValue("1234567890123456"), "active");
        List<AccessLogEntry> log = List.of(
            new AccessLogEntry("2026-12-17 15:00", "103.xx.xx.xx", "Chrome/Windows")
        );
        return Templates.index(user, credential, log);
    }

    private String maskValue(String value) {
        if (value == null || value.length() <= 4) return "****";
        return "**** **** **** " + value.substring(value.length() - 4);
    }

    public record UserView(String name) {}
    public record CredentialView(String masked, String status) {}
    public record AccessLogEntry(String timestamp, String ip, String device) {}
}