package org.popayall.auth;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/login")
public class LoginResource {

    @CheckedTemplate
    static class Templates {
        static native TemplateInstance index(String reason);
    }

    @GET
    @Produces(MediaType.TEXT_HTML)
    public String login(@QueryParam("reason") String reason) {
        return Templates.index(reason).render();
    }
}