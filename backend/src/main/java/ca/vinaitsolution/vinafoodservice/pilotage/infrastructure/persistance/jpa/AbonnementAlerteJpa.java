package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.abonnement_alerte} (ADR 0009) : une cible de l'abonnement d'une personne ou d'un rôle, jamais modifiée. */
@Entity
@Table(schema = "pilotage", name = "abonnement_alerte")
@IdClass(AbonnementAlerteJpa.Cle.class)
public class AbonnementAlerteJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String abonneNature;

    private String abonne;

    private UUID siteId;

    private String type;

    private String modifiePar;

    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Nature et référence de l'abonné. */
    public record Abonne(String nature, String reference) {
    }

    /** Site (nul : tous) et type d'alerte. */
    public record Cible(UUID siteId, String type) {
    }

    /** Auteur (sujet) et instant. */
    public record Trace(String par, Instant le) {
    }

    protected AbonnementAlerteJpa() {
    }

    public AbonnementAlerteJpa(Cle cle, Abonne abonne, Cible cible, Trace trace) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.abonneNature = abonne.nature();
        this.abonne = abonne.reference();
        this.siteId = cible.siteId();
        this.type = cible.type();
        this.modifiePar = trace.par();
        this.modifieLe = trace.le();
    }

    public String abonneNature() {
        return abonneNature;
    }

    public String abonne() {
        return abonne;
    }

    public UUID siteId() {
        return siteId;
    }

    public String type() {
        return type;
    }
}
