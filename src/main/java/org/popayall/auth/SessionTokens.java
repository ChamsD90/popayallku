package org.popayall.auth;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import jakarta.enterprise.context.ApplicationScoped;

/**
 * Satu-satunya tempat format token SESSION didefinisikan.
 * Format: base64url(iv || AES-GCM(username + "|" + exp))
 */
@ApplicationScoped
public class SessionTokens {

    @ConfigProperty(name = "app.session.key") // base64, 32 bytes (AES-256)
    String sessionKey;

    private final SecureRandom random = new SecureRandom();

    public String issue(String username, Duration ttl) {
        try {
            long exp = Instant.now().plus(ttl).getEpochSecond();
            byte[] iv = new byte[12];
            random.nextBytes(iv);
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(128, iv));
            byte[] enc = c.doFinal((username + "|" + exp).getBytes(StandardCharsets.UTF_8));
            byte[] out = ByteBuffer.allocate(iv.length + enc.length).put(iv).put(enc).array();
            return Base64.getUrlEncoder().withoutPadding().encodeToString(out);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Mengembalikan username, atau null jika token rusak, dimanipulasi, atau kedaluwarsa. */
    public String verify(String token) {
        try {
            byte[] in = Base64.getUrlDecoder().decode(token);
            if (in.length < 12 + 16) return null;
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, in, 0, 12));
            String plain = new String(c.doFinal(in, 12, in.length - 12), StandardCharsets.UTF_8);
            int i = plain.lastIndexOf('|');
            if (i <= 0) return null;
            long exp = Long.parseLong(plain.substring(i + 1));
            return Instant.now().getEpochSecond() < exp ? plain.substring(0, i) : null;
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            return null; // base64 rusak, tag salah, atau angka salah
        }
    }

    private SecretKeySpec key() {
        return new SecretKeySpec(Base64.getDecoder().decode(sessionKey), "AES");
    }
}