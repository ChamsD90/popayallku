package org.popayall.auth;

import java.net.URI;
import java.util.List;
import java.util.Optional;

import org.jboss.resteasy.reactive.server.ServerRequestFilter;

import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.Response;

/**
 * Melindungi path tertentu dengan cookie SESSION.
 * Belum login -> /auth/login?reason=login_required
 * Sesi rusak/habis -> /auth/login?reason=session_expired
 */
public class AuthFilter {

    /** Nama property di request untuk mengambil username di resource. */
    public static final String USER_PROPERTY = "session.user";

    // Tambahkan prefix lain di sini jika ada halaman yang perlu login.
    private static final List<String> PROTECTED_PREFIXES = List.of("/dashboard");

    @Inject
    SessionTokens tokens;

    @ServerRequestFilter(priority = Priorities.AUTHENTICATION)
    public Optional<Response> check(ContainerRequestContext ctx) {
        String raw = ctx.getUriInfo().getPath();
        final String path = raw.startsWith("/") ? raw : "/" + raw;

        boolean protectedPath = PROTECTED_PREFIXES.stream()
                .anyMatch(p -> path.equals(p) || path.startsWith(p + "/"));
        if (!protectedPath) {
            return Optional.empty();
        }

        Cookie cookie = ctx.getCookies().get("SESSION");
        if (cookie == null || cookie.getValue() == null || cookie.getValue().isBlank()) {
            return Optional.of(redirect("login_required"));
        }

        String user = tokens.verify(cookie.getValue());
        if (user == null) {
            return Optional.of(redirect("session_expired"));
        }

        ctx.setProperty(USER_PROPERTY, user);
        return Optional.empty();
    }

    private static Response redirect(String reason) {
        return Response.seeOther(URI.create("/auth/login?reason=" + reason)).build();
    }
}