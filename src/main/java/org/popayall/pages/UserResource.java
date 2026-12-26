package org.popayall.pages;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.imageio.ImageIO;

import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;
import org.popayall.auth.AuthFilter;
import org.popayall.entity.User;
import org.popayall.storage.DriveUploader;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

@Path("/user")
public class UserResource {

    private static final Logger LOG = Logger.getLogger(UserResource.class);

    @Inject
    DriveUploader drive;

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

    @POST
    @Path("/created")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Transactional
    public Response createdUser(
            @RestForm("username") String username,
            @RestForm("password") String password,
            @RestForm("role") String role,
            @RestForm("avatar") FileUpload avatar) {

        if (username == null || username.isBlank()
                || password == null || password.isBlank()
                || role == null || role.isBlank()) {
            return redirect("error&reason=kosong");
        }

        String cleanUsername = username.trim();
        String cleanRole = role.trim();

        if (User.find("username", cleanUsername).firstResult() != null) {
            return redirect("error&reason=username");
        }

        String photoId = null;
        if (avatar != null && avatar.size() > 0) {
            String contentType = avatar.contentType();
            if (avatar.size() > 5 * 1024 * 1024
                    || contentType == null || !contentType.startsWith("image/")) {
                return redirect("error&reason=file");
            }

            try {
                var image = ImageIO.read(avatar.uploadedFile().toFile());
                if (image == null) {
                    return redirect("error&reason=format");
                }

                var out = new ByteArrayOutputStream();
                ImageIO.write(image, "png", out);

                photoId = drive.upload(fileName(cleanUsername, cleanRole), out.toByteArray());
            } catch (IOException e) {
                LOG.error("Upload foto gagal", e);
                return redirect("error&reason=drive");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return redirect("error&reason=drive");
            }
        }

        User user = new User();
        user.username = cleanUsername;
        user.password = BcryptUtil.bcryptHash(password);
        user.role = cleanRole;
        user.photoId = photoId;
        user.persist();

        return redirect("ok");
    }

    private String fileName(String username, String role) {
        String time = LocalDateTime.now(ZoneId.of("Asia/Jakarta"))
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        return (username + "_" + role).replaceAll("[^A-Za-z0-9_-]", "-") + "_" + time + ".png";
    }

    private Response redirect(String status) {
        LOG.info("Simpan user: " + status);
        return Response.seeOther(URI.create("/user?status=" + status)).build();
    }

    public record UserView(String name) {}

    
}