package org.popayall.auth;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.HexFormat;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import io.agroal.api.AgroalDataSource;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;

@Path("/auth")
public class LoginResource {

    private static final String LOGIN_PATH = "/auth/login";
    private static final Duration SESSION_TTL = Duration.ofHours(1);

    @Inject
    AgroalDataSource ds;

    @Inject
    SessionTokens tokens;

    // true di production (HTTPS). Untuk dev lokal via http: %dev.app.cookie.secure=false
    @ConfigProperty(name = "app.cookie.secure", defaultValue = "true")
    boolean cookieSecure;

    @CheckedTemplate
    static class Templates {
        static native TemplateInstance index(String reason);
    }

    // GET /auth -> alihkan ke halaman login
    @GET
    public Response root(@QueryParam("reason") String reason) {
        String target = LOGIN_PATH;
        if (reason != null && !reason.isBlank()) {
            target += "?reason=" + URLEncoder.encode(reason, StandardCharsets.UTF_8);
        }
        return redirect(target);
    }

    // GET /auth/login -> tampilkan halaman login
    @GET
    @Path("/login")
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance login(@QueryParam("reason") String reason) {
        return Templates.index(reason);
    }

    // POST /auth/login -> proses submit form
    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public Response authenticate(@FormParam("username") String username,
                                 @FormParam("password") String password) {
        try {
            if (username == null || username.isBlank()
                    || password == null || password.isBlank()) {
                return redirect(LOGIN_PATH + "?reason=empty");
            }

            String cleanUsername = username.trim();

            if (!credentialsValid(cleanUsername, sha256Hex(password))) {
                return redirect(LOGIN_PATH + "?reason=invalid");
            }

            NewCookie cookie = new NewCookie.Builder("SESSION")
                    .value(tokens.issue(cleanUsername, SESSION_TTL))
                    .path("/")
                    .httpOnly(true)
                    .secure(cookieSecure)
                    .sameSite(NewCookie.SameSite.STRICT)
                    .maxAge((int) SESSION_TTL.toSeconds())
                    .build();

            return Response.seeOther(URI.create("/dashboard")).cookie(cookie).build();

        } catch (RuntimeException e) {
            org.jboss.logging.Logger.getLogger(LoginResource.class).error("LOGIN GAGAL", e);
            throw e;
        }
    }

    // POST /auth/logout -> hapus cookie, kembali ke login
    @POST
    @Path("/logout")
    public Response logout() {
        NewCookie expired = new NewCookie.Builder("SESSION")
                .value("")
                .path("/")              // harus sama dengan saat login
                .httpOnly(true)
                .secure(cookieSecure)   // harus sama dengan saat login
                .sameSite(NewCookie.SameSite.STRICT)
                .maxAge(0)
                .build();

        return Response.seeOther(URI.create(LOGIN_PATH + "?reason=logout"))
                .cookie(expired)
                .build();
    }

    private boolean credentialsValid(String username, String passwordHash) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ? AND password = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, passwordHash);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) == 1;
            }
        } catch (SQLException e) {
            throw new WebApplicationException("Login failed", e, 500);
        }
    }

    private static String sha256Hex(String input) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private Response redirect(String path) {
        return Response.seeOther(URI.create(path)).build();
    }
}