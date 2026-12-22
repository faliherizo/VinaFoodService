package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/**
 * Entité JPA de {@code approvisionnement.compteur_commande} (ADR 0189) : dernier rang attribué par tenant et par année. Jamais chargée :
 * créée par une insertion HQL sans effet si la ligne existe, avancée par une mise à jour HQL qui en prend le verrou, lue par projection.
 */
@Entity
@Table(schema = "approvisionnement", name = "compteur_commande")
@IdClass(CompteurCommandeJpa.Cle.class)
public class CompteurCommandeJpa {

    @Id
    private UUID locataireId;

    @Id
    private int annee;

    private int dernier;

    /** Tenant et année. */
    public record Cle(UUID locataireId, int annee) implements Serializable {
    }

    protected CompteurCommandeJpa() {
    }

    public int dernier() {
        return dernier;
    }
}
