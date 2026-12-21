package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.avis_alerte} (ADR 0009) : avis d'une alerte à un destinataire ; seule sa lecture se modifie. */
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

    /** Alerte visée : clé, type et site. */
    public record Objet(String cle, String type, UUID siteId) {
    }

    protected AvisAlerteJpa() {
    }

    /** Avis émis, pas encore lu. */
    public AvisAlerteJpa(Cle identite, String destinataire, Objet objet, Instant emisLe) {
        this.locataireId = identite.locataireId();
        this.id = identite.id();
        this.destinataire = destinataire;
        this.cle = objet.cle();
        this.type = objet.type();
        this.siteId = objet.siteId();
        this.emisLe = emisLe;
    }

    public UUID locataireId() {
        return locataireId;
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
