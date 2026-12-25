package org.popayall.security;

import java.util.HashMap;
import java.util.Map;

import org.popayall.auth.SessionTokens;

import io.quarkus.vertx.http.runtime.filters.Filters;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

@ApplicationScoped
public class RequestTracer {

    @Inject AuditTrail audit;
    @Inject SessionTokens tokens;

    void register(@Observes Filters filters) {
        filters.register(rc -> {
            long start = System.currentTimeMillis();
            String method = rc.request().method().name();
            String path = rc.request().path();
            var cookie = rc.request().getCookie("SESSION");
            String name = cookie == null ? null : tokens.verify(cookie.getValue());
            String user = name == null ? "anonymous" : name;

            rc.addEndHandler(done -> {
                int status = rc.response().getStatusCode();
                Map<String, Object> data = new HashMap<>();
                data.put("method", method);
                data.put("path", path);
                data.put("status", status);
                data.put("ms", System.currentTimeMillis() - start);
                data.put("ip", rc.request().remoteAddress().host());

                String location = rc.response().headers().get("Location");
                if (location != null) data.put("redirectTo", location.split("\\?")[0]);

                audit.record(status >= 300 && status < 400 ? "redirect" : "request", user, data);
            });
            rc.next();
        }, 1000);
    }
}