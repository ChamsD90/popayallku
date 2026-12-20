package org.popayall.auth;

import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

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
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;

@Path("/auth")
public class LoginResource {

    private static final org.jboss.logging.Logger LOG =
            org.jboss.logging.Logger.getLogger(LoginResource.class);

    @Inject
    AgroalDataSource ds;

    @ConfigProperty(name = "app_session_key")
    String sessionKey;

    // Set true di production (HTTPS). Default false hanya untuk dev lokal via http.
    @ConfigProperty(name = "app.cookie.secure", defaultValue = "false")
    boolean cookieSecure;

    @CheckedTemplate
    static class Templates {
        static native TemplateInstance index(String reason);
    }

    // GET /auth
    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance login(@QueryParam("reason") String reason) {
        return Templates.index(reason);
    }

    // POST /auth/login
    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public Response authenticate(@FormParam("username") String username,
                                 @FormParam("password") String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return redirect("/auth?reason=empty");
        }

        String cleanUsername = username.trim();

        if (!credentialsValid(cleanUsername, sha256Hex(password))) {
            return redirect("/auth?reason=invalid");
        }

        long expiresAt = Instant.now().plus(Duration.ofHours(1)).getEpochSecond();
        String token = encrypt(cleanUsername + "|" + expiresAt);
        NewCookie cookie = new NewCookie.Builder("SESSION")
                .value(token)
                .path("/")
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite(NewCookie.SameSite.STRICT)
                .maxAge(3600)
                .build();
        return Response.seeOther(URI.create("/dashboard")).cookie(cookie).build();
    }

    /**
     * Cocokkan USERNAME dan password. Hash dibandingkan dengan MessageDigest.isEqual
     * (waktu konstan). Tidak ada logging username/password/hash.
     */
    private boolean credentialsValid(String username, String passwordHash) {
        String sql = "SELECT password FROM users WHERE username = ?";
        try (Connection c = ds.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                String stored = rs.getString(1);
                return stored != null && MessageDigest.isEqual(
                        stored.getBytes(StandardCharsets.UTF_8),
                        passwordHash.getBytes(StandardCharsets.UTF_8));
            }
        } catch (SQLException e) {
            LOG.error("Login query failed", e);
            return false;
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

    private String encrypt(String plain) {
        try {
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(Base64.getDecoder().decode(sessionKey), "AES"),
                    new GCMParameterSpec(128, iv));
            byte[] enc = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(iv.length + enc.length).put(iv).put(enc).array();
            return Base64.getUrlEncoder().withoutPadding().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private Response redirect(String path) {
        return Response.seeOther(URI.create(path)).build();
    }
}
package org.popayall.auth;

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
import org.eclipse.microprofile.config.inject.ConfigProperty;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Path("/login")
public class LoginResource {

    @Inject
    AgroalDataSource ds;

    @ConfigProperty(name = "app.session.key") // base64, 32 bytes (AES-256)
    String sessionKey;

    @CheckedTemplate
    static class Templates {
        static native TemplateInstance index(String reason);
    }

    // Tampilkan halaman login
    @GET
    @Produces(MediaType.TEXT_HTML)
    public TemplateInstance login(@QueryParam("reason") String reason) {
        return Templates.index(reason);
    }

    // Proses submit form login
    @POST
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    public Response authenticate(@FormParam("username") String username,
                                 @FormParam("password") String password) {

        if (username == null || username.isBlank()
                || password == null || password.isBlank()) {
            return redirect("/login?reason=empty");
        }

        String passwordHash = sha256Hex(password);

        if (!credentialsValid(username, passwordHash)) {
            // halaman login menampilkan "Username atau password salah"
            return redirect("/login?reason=invalid");
        }

        long expiresAt = Instant.now().plus(Duration.ofHours(1)).getEpochSecond();
        String token = encrypt(username + "|" + expiresAt);

        NewCookie cookie = new NewCookie.Builder("SESSION")
                .value(token)
                .path("/")
                .httpOnly(true)
                .secure(true) // set false hanya untuk dev lokal via http
                .sameSite(NewCookie.SameSite.STRICT)
                .maxAge(3600)
                .build();

        return Response.seeOther(URI.create("/dashboard")).cookie(cookie).build();
    }

    private boolean credentialsValid(String username, String passwordHash) {
        String sql = "SELECT COUNT(*) FROM users WHERE username = ? AND password_hash = ?";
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

    // AES-256-GCM: output = base64url(iv || ciphertext+tag)
    private String encrypt(String plain) {
        try {
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE,
                    new SecretKeySpec(Base64.getDecoder().decode(sessionKey), "AES"),
                    new GCMParameterSpec(128, iv));
            byte[] enc = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(iv.length + enc.length).put(iv).put(enc).array();
            return Base64.getUrlEncoder().withoutPadding().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    private Response redirect(String path) {
        return Response.seeOther(URI.create(path)).build();
    }
}