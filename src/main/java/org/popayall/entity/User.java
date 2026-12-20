package org.popayall.entity;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import io.quarkus.elytron.security.common.BcryptUtil;
import io.quarkus.hibernate.orm.panache.PanacheEntity;
import io.quarkus.security.jpa.Password;
import io.quarkus.security.jpa.PasswordType;
import io.quarkus.security.jpa.Roles;
import io.quarkus.security.jpa.UserDefinition;
import io.quarkus.security.jpa.Username;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

@Entity
@Table(name = "users")
@UserDefinition
public class User extends PanacheEntity {

    @Username
    @Column(nullable = false, unique = true, length = 100)
    public String username;

    @Password(PasswordType.MCF) // bcrypt hash
    @Column(nullable = false)
    public String password;

    @Roles
    @Column(nullable = false, length = 50)
    public String role;

    @Lob
    @Basic(fetch = FetchType.LAZY) // untuk image
    public byte[] avatar;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    public Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    public Instant updatedAt;

    @Column(name = "deleted_at")
    public Instant deletedAt; // diisi manual untuk soft delete

    // ===== Helper =====

    public static void add(String username, String rawPassword, String role) {
        User u = new User();
        u.username = username;
        u.password = BcryptUtil.bcryptHash(rawPassword);
        u.role = role;
        u.persist();
    }

    public static User findActiveByUsername(String username) {
        return find("username = ?1 and deletedAt is null", username).firstResult();
    }

    public void softDelete() {
        this.deletedAt = Instant.now();
    }
}