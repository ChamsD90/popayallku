package org.popayall.pages;

import java.util.List;

import org.popayall.auth.AuthFilter;
import org.popayall.entity.User;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;

@Path("/user")
public class UserResource {

    @CheckedTemplate
    static class Templates {
        static native TemplateInstance index(UserView user, List<User> staff);
    }

    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance index(@Context ContainerRequestContext ctx) {
        String username = (String) ctx.getProperty(AuthFilter.USER_PROPERTY);
        UserView user = new UserView(username != null ? username : "Guest");

        List<User> staff = User.listAll();

        return Templates.index(user, staff);
    }

    public record UserView(String name) {}
}