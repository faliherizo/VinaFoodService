package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code integration.echange}, en ajout seul : résumé d'un échange, jamais son contenu. */
@Entity
@Table(schema = "integration", name = "echange")
@IdClass(EnvoiBonJpa.Cle.class)
public class EchangeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "fournisseur_id", nullable = false, updatable = false)
    private UUID fournisseurId;

    @Column(nullable = false, updatable = false)
    private String type;

    @Column(nullable = false, updatable = false)
    private String resultat;

    @Column(nullable = false, updatable = false)
    private Instant le;

    @Column(name = "duree_ms", nullable = false, updatable = false)
    private long dureeMs;

    @Column(nullable = false, updatable = false)
    private int volume;

    @Column(nullable = false, updatable = false)
    private int quarantaine;

    @Column(updatable = false)
    private String code;

    @Column(updatable = false)
    private String reference;

    /** Fournisseur, type, issue, instant et durée. */
    public record Nature(UUID fournisseurId, String type, String resultat, Instant le, long dureeMs) {
    }

    /** Volume, quarantaine, code et référence ({@code null} : absents). */
    public record Resume(int volume, int quarantaine, String code, String reference) {
    }

    protected EchangeJpa() {
    }

    public EchangeJpa(EnvoiBonJpa.Cle cle, Nature nature, Resume resume) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.fournisseurId = nature.fournisseurId();
        this.type = nature.type();
        this.resultat = nature.resultat();
        this.le = nature.le();
        this.dureeMs = nature.dureeMs();
        this.volume = resume.volume();
        this.quarantaine = resume.quarantaine();
        this.code = resume.code();
        this.reference = resume.reference();
    }

    public EnvoiBonJpa.Cle cle() {
        return new EnvoiBonJpa.Cle(locataireId, id);
    }

    public Nature nature() {
        return new Nature(fournisseurId, type, resultat, le, dureeMs);
    }

    public Resume resume() {
        return new Resume(volume, quarantaine, code, reference);
    }
}
