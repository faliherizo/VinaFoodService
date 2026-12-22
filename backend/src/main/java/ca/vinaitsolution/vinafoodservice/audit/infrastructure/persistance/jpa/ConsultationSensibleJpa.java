package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code audit.consultation_sensible} (preuve, ADR 0189) : écrite une fois, jamais modifiée — le rôle applicatif n'a ni
 * {@code UPDATE} ni {@code DELETE} sur la table.
 */
@Entity
@Table(schema = "audit", name = "consultation_sensible")
@IdClass(ConsultationSensibleJpa.Cle.class)
public class ConsultationSensibleJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String acteur;

    @Column(nullable = false, updatable = false)
    private String nature;

    @Column(name = "personne_id", nullable = false, updatable = false)
    private UUID personneId;

    @Column(name = "element_id", nullable = false, updatable = false)
    private UUID elementId;

    @Column(updatable = false)
    private String motif;

    @Column(nullable = false, updatable = false)
    private Instant horodatage;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Nature, personne et élément consultés, motif ({@code null} : aucun). */
    public record Detail(String nature, UUID personneId, UUID elementId, String motif) {
    }

    protected ConsultationSensibleJpa() {
    }

    public ConsultationSensibleJpa(Cle cle, String acteur, Detail detail, Instant horodatage) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.acteur = acteur;
        this.nature = detail.nature();
        this.personneId = detail.personneId();
        this.elementId = detail.elementId();
        this.motif = detail.motif();
        this.horodatage = horodatage;
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public String acteur() {
        return acteur;
    }

    public Detail detail() {
        return new Detail(nature, personneId, elementId, motif);
    }

    public Instant horodatage() {
        return horodatage;
    }
}
