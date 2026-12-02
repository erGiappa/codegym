package com.codegym.catalog;

import java.time.Instant;

import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.server.ResponseStatusException;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;

/** Campi comuni alle entità del catalogo, compreso il campo `version` per l'optimistic locking. */
@MappedSuperclass
public abstract class CatalogEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    @Column(nullable = false)
    private String title;

    public Long getId() { return id; }
    public Long getVersion() { return version; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getTitle() { return title; }

    /** Confronta la version inviata dal client con quella attuale: se diversa, 409 (optimistic locking). */
    public void checkVersion(Long clientVersion) {
        if (clientVersion == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Il campo version è obbligatorio");
        }
        if (!clientVersion.equals(version)) {
            throw new ObjectOptimisticLockingFailureException(getClass(), id);
        }
    }
    public void setTitle(String title) { this.title = title; }
}
