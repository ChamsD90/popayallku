package org.popayall.auth;

import java.net.URI;
import java.security.Principal;
import java.util.Optional;

import org.jboss.resteasy.reactive.server.ServerRequestFilter;

import jakarta.inject.Inject;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Cookie;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;

public class AuthFilter {

    @Inject
    SessionTokens tokens;

    @ServerRequestFilter
    public Optional<Response> check(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();
        if (!path.startsWith("/dashboard")) {          // add other protected prefixes here
            return Optional.empty();
        }
        Cookie cookie = ctx.getCookies().get("SESSION");
        String user = cookie == null ? null : tokens.verify(cookie.getValue());
        if (user == null) {
            return Optional.of(Response.seeOther(URI.create("/auth/login?reason=expired")).build());
        }
        ctx.setSecurityContext(new SecurityContext() {
            public Principal getUserPrincipal() { return () -> user; }
            public boolean isUserInRole(String role) { return false; }
            public boolean isSecure() { return ctx.getSecurityContext().isSecure(); }
            public String getAuthenticationScheme() { return "SESSION"; }
        });
        return Optional.empty();
    }
}