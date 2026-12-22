package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.compteur_demande} (ADR 0189) : dernier rang de demande attribué par tenant, nature et année. Créée
 * par une insertion sans effet si la ligne existe, avancée par une mise à jour qui en prend le verrou. Jamais chargée ni modifiée
 * en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "compteur_demande")
@IdClass(CompteurDemandeJpa.Cle.class)
public class CompteurDemandeJpa {

    @Id
    private UUID locataireId;

    @Id
    private String nature;

    @Id
    private int annee;

    private int dernier;

    /** Clé composée. */
    public record Cle(UUID locataireId, String nature, int annee) implements Serializable {
    }

    protected CompteurDemandeJpa() {
    }
}
