package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code pilotage.abonnement_alerte} (ADR 0009), en lecture : une cible de l'abonnement d'une personne ou d'un rôle. */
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

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected AbonnementAlerteJpa() {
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
