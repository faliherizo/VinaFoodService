package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.avis_alerte} (ADR 0009), en lecture : avis d'une alerte à un destinataire. */
@Entity
@Table(schema = "pilotage", name = "avis_alerte")
@IdClass(AvisAlerteJpa.Cle.class)
public class AvisAlerteJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String destinataire;

    private String cle;

    private String type;

    private UUID siteId;

    private Instant emisLe;

    private Instant luLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected AvisAlerteJpa() {
    }

    public UUID id() {
        return id;
    }

    public String destinataire() {
        return destinataire;
    }

    public String cle() {
        return cle;
    }

    public String type() {
        return type;
    }

    public UUID siteId() {
        return siteId;
    }

    public Instant emisLe() {
        return emisLe;
    }

    public Instant luLe() {
        return luLe;
    }
}
