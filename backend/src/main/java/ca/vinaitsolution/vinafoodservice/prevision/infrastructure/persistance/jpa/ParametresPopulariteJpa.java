package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code prevision.parametres_popularite} (ADR 0009), en lecture : une ligne par tenant, écrite par insertion
 * (version 1) puis par mise à jour conditionnelle sur la version lue (ADR 0040).
 */
@Entity
@Table(schema = "prevision", name = "parametres_popularite")
public class ParametresPopulariteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "strategie", nullable = false)
    private String strategie;

    @Column(name = "fenetre_jours", nullable = false)
    private int fenetreJours;

    @Column(name = "ecart_saison_jours", nullable = false)
    private int ecartSaisonJours;

    @Column(name = "minimum_observations", nullable = false)
    private int minimumObservations;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    protected ParametresPopulariteJpa() {
    }

    public ParametresPopulariteJpa(UUID locataireId, Reglage reglage, Revision revision) {
        this.locataireId = locataireId;
        this.strategie = reglage.strategie();
        this.fenetreJours = reglage.fenetreJours();
        this.ecartSaisonJours = reglage.ecartSaisonJours();
        this.minimumObservations = reglage.minimumObservations();
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    /** Le réglage enregistré. */
    public record Reglage(String strategie, int fenetreJours, int ecartSaisonJours, int minimumObservations) {
    }

    /** Sa révision. */
    public record Revision(long version, String par, Instant le) {
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Reglage reglage() {
        return new Reglage(strategie, fenetreJours, ecartSaisonJours, minimumObservations);
    }

    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe);
    }
}
