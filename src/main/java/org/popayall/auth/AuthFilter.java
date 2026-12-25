package org.popayall.auth;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.popayall.security.AuditTrail;

import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.Response;

public class AuthFilter {

    public static final String USER_PROPERTY = "session.user";

    private static final List<String> PROTECTED_PREFIXES = List.of("/dashboard", "/audit");

    @Inject SessionTokens tokens;
    @Inject AuditTrail audit;

    @ServerRequestFilter(priority = Priorities.AUTHENTICATION)
    public Optional<Response> check(ContainerRequestContext ctx) {
        String raw = ctx.getUriInfo().getPath();
        final String path = raw.startsWith("/") ? raw : "/" + raw;

        if (PROTECTED_PREFIXES.stream().noneMatch(p -> path.equals(p) || path.startsWith(p + "/"))) {
            return Optional.empty();
        }

        Cookie cookie = ctx.getCookies().get("SESSION");
        if (cookie == null || cookie.getValue() == null || cookie.getValue().isBlank()) {
            return deny(path, "login_required");
        }

        String user = tokens.verify(cookie.getValue());
        if (user == null) return deny(path, "session_expired");

        ctx.setProperty(USER_PROPERTY, user);
        return Optional.empty();
    }

    private Optional<Response> deny(String path, String reason) {
        audit.record("access_denied", "anonymous", Map.of("path", path, "reason", reason));
        return Optional.of(Response.seeOther(URI.create("/auth/login?reason=" + reason)).build());
    }
}