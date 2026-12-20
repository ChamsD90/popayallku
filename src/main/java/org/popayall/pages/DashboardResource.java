package org.popayall.pages;
<<<<<<< HEAD

import java.util.List;

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
=======
 
import java.util.List; 

import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.annotation.security.RolesAllowed;
>>>>>>> c3e5ab5e239a77523e6677fa248236b8fea4ec66
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/dashboard")
public class DashboardResource {
<<<<<<< HEAD

    @CheckedTemplate
    static class Templates {
        static native TemplateInstance index(UserView user, CredentialView credential, List<AccessLogEntry> accessLog);
    }

    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance dashboard() {
=======
 
  @CheckedTemplate
  static class Templates {
      static native TemplateInstance index(UserView user, CredentialView credential, List<AccessLogEntry> accessLog);
  }


  @GET
  @RolesAllowed("user")
  @Produces(MediaType.TEXT_HTML)
  public TemplateInstance dashboard() {
>>>>>>> c3e5ab5e239a77523e6677fa248236b8fea4ec66
        UserView user = new UserView("popayall_user");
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