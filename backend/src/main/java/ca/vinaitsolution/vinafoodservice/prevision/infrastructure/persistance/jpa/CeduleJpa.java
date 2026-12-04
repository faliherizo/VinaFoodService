package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code prevision.cedule} (ADR 0009) ; le site est une référence logique vers le module organisation. */
@Entity
@Table(schema = "prevision", name = "cedule")
public class CeduleJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "contingent_id", nullable = false, updatable = false)
    private UUID contingentId;

    @Column(name = "site_id", nullable = false, updatable = false)
    private UUID siteId;

    @Column(name = "jours_presents", nullable = false, updatable = false)
    private int joursPresents;

    @Column(name = "jours_absents", nullable = false, updatable = false)
    private int joursAbsents;

    @Column(name = "premiere_arrivee", nullable = false, updatable = false)
    private LocalDate premiereArrivee;

    protected CeduleJpa() {
    }

    /** Identifiants, puis horaire. */
    public record Identite(UUID id, UUID locataireId, UUID contingentId, UUID siteId) {
    }

    public CeduleJpa(Identite identite, int joursPresents, int joursAbsents, LocalDate premiereArrivee) {
        this.id = identite.id();
        this.locataireId = identite.locataireId();
        this.contingentId = identite.contingentId();
        this.siteId = identite.siteId();
        this.joursPresents = joursPresents;
        this.joursAbsents = joursAbsents;
        this.premiereArrivee = premiereArrivee;
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID contingentId() {
        return contingentId;
    }

    public UUID siteId() {
        return siteId;
    }

    public int joursPresents() {
        return joursPresents;
    }

    public int joursAbsents() {
        return joursAbsents;
    }

    public LocalDate premiereArrivee() {
        return premiereArrivee;
    }
}
