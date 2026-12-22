package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.ligne_imputation_en_echec} (ADR 0189) : ligne d'écriture d'un fait en échec, en ajout seul. Jamais
 * chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "ligne_imputation_en_echec")
@IdClass(LigneImputationEnEchecJpa.Cle.class)
public class LigneImputationEnEchecJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID imputationId;

    @Id
    private int rang;

    private UUID siteId;

    private String nature;

    private BigDecimal montant;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID imputationId, int rang) implements Serializable {
    }

    protected LigneImputationEnEchecJpa() {
    }
}
