package org.popayall.security;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jboss.logging.Logger;

import io.quarkus.security.identity.SecurityIdentity;
import io.vertx.ext.web.RoutingContext;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriBuilder;
import jakarta.ws.rs.ext.Provider;

@Provider
@Priority(Priorities.AUTHORIZATION)
@ApplicationScoped
public class SecureAccessMiddleware implements ContainerRequestFilter {

    private static final Logger log = Logger.getLogger(SecureAccessMiddleware.class);

    @Inject SecurityIdentity identity;
    @Inject RoutingContext routingContext;

    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();
        if (!path.startsWith("dashboard")) {
            return;
        }

        String ip = routingContext.request().remoteAddress().host();
        String ua = ctx.getHeaderString("User-Agent");
        String user = identity.isAnonymous() ? "anonymous" : identity.getPrincipal().getName();

        // belum login sama sekali
        if (identity.isAnonymous()) {
            redirectToLogin(ctx, "login_required");
            return;
        }

        ModelsFeedback feedback = EncryptingSecureMonitoring.verifyContext(user, ip, ua);
        if (!feedback.passed()) {
            log.warnf("Access blocked user=%s ip=%s reason=%s", user, ip, feedback.reason());
            redirectToLogin(ctx, "step_up_required");
            return;
        }

        boolean mfaOk = Boolean.TRUE.equals(identity.getAttribute("mfa_verified"));
        if (!EncryptingSecureMonitoring.authorizeDecryption(mfaOk)) {
            log.warnf("Decryption denied user=%s (MFA not verified)", user);
            redirectToLogin(ctx, "mfa_required");
            return;
        }

        // lolos semua — biarkan lanjut ke DashboardResource
    }

    private void redirectToLogin(ContainerRequestContext ctx, String reason) {
    ctx.abortWith(Response.seeOther(
        UriBuilder.fromPath("/auth/login").queryParam("reason", reason).build()
    ).build());
}
    
  // ---- logic verifikasi + otorisasi decrypt ----
    static class EncryptingSecureMonitoring {

        static ModelsFeedback verifyContext(String user, String ip, String userAgent) {
            boolean knownIp = LoginHistoryStore.isKnownIp(user, ip);
            boolean knownDevice = LoginHistoryStore.isKnownDevice(user, userAgent);

            if (!knownIp && !knownDevice) {
                return ModelsFeedback.blocked(
                    "Anomaly detected: new device and new location",
                    Response.Status.FORBIDDEN,
                    "step-up verification required"
                );
            }
            LoginHistoryStore.record(user, ip, userAgent, Instant.now());
            return ModelsFeedback.ok();
        }

        static boolean authorizeDecryption(boolean mfaVerified) {
            return mfaVerified;
        }
    }

    // ---- model hasil verifikasi ----
    static class ModelsFeedback {
        private final boolean passed;
        private final String reason;
        private final Response.Status statusCode;
        private final String requiredAction;

        private ModelsFeedback(boolean passed, String reason, Response.Status statusCode, String requiredAction) {
            this.passed = passed;
            this.reason = reason;
            this.statusCode = statusCode;
            this.requiredAction = requiredAction;
        }

        static ModelsFeedback ok() { return new ModelsFeedback(true, null, null, null); }
        static ModelsFeedback blocked(String reason, Response.Status status, String action) {
            return new ModelsFeedback(false, reason, status, action);
        }

        boolean passed() { return passed; }
        String reason() { return reason; }
        Response.Status statusCode() { return statusCode; }
        String requiredAction() { return requiredAction; }
    }

    // ---- histori login (placeholder, ganti Panache/DB di production) ----
    static class LoginHistoryStore {
        private static final Map<String, List<String>> KNOWN_IPS = new ConcurrentHashMap<>();
        private static final Map<String, List<String>> KNOWN_DEVICES = new ConcurrentHashMap<>();

        static boolean isKnownIp(String user, String ip) {
            return KNOWN_IPS.getOrDefault(user, List.of()).contains(ip);
        }

        static boolean isKnownDevice(String user, String ua) {
            return KNOWN_DEVICES.getOrDefault(user, List.of()).contains(ua);
        }

        static void record(String user, String ip, String ua, Instant at) {
            KNOWN_IPS.computeIfAbsent(user, k -> new ArrayList<>()).add(ip);
            KNOWN_DEVICES.computeIfAbsent(user, k -> new ArrayList<>()).add(ua);
        }
    }

    //
} 