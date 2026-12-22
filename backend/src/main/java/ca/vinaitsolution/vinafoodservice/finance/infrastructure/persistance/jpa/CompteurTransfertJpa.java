package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.compteur_transfert} (ADR 0189) : dernier rang de transfert attribué par tenant et année. Créée par
 * une insertion sans effet si la ligne existe, avancée par une mise à jour qui en prend le verrou. Jamais chargée ni modifiée en
 * session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "compteur_transfert")
@IdClass(CompteurTransfertJpa.Cle.class)
public class CompteurTransfertJpa {

    @Id
    private UUID locataireId;

    @Id
    private int annee;

    private int dernier;

    /** Clé composée. */
    public record Cle(UUID locataireId, int annee) implements Serializable {
    }

    protected CompteurTransfertJpa() {
    }
}
