package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code organisation.affectation_site} (ADR 0009) : partenaire et site référencés par identifiant, sans association ; seule la
 * fin change, une fois, par mise à jour conditionnelle. L'instant d'écriture est celui de la base à l'insertion.
 */
@Entity
@Table(schema = "organisation", name = "affectation_site")
@IdClass(AffectationSiteJpa.Cle.class)
public class AffectationSiteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Embedded
    private Rattachement rattachement;

    @Embedded
    private Periode periode;

    @Column(name = "modifie_le", insertable = false)
    private Instant modifieLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Partenaire et site desservi. */
    @Embeddable
    public record Rattachement(@Column(name = "partenaire_id", nullable = false, updatable = false) UUID partenaireId,
                               @Column(name = "installation_id", nullable = false, updatable = false) UUID installationId) {
    }

    /** Premier jour inclus, fin exclue (absente : affectation ouverte). */
    @Embeddable
    public record Periode(@Column(nullable = false, updatable = false) LocalDate debut, LocalDate fin) {
    }

    protected AffectationSiteJpa() {
    }

    public AffectationSiteJpa(Cle cle, Rattachement rattachement, Periode periode) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.rattachement = rattachement;
        this.periode = periode;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public Rattachement rattachement() {
        return rattachement;
    }

    public Periode periode() {
        return periode;
    }
}
