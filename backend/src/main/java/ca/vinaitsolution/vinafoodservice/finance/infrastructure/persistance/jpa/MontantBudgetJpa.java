package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.montant_budget} (ADR 0189) : montant mensuel d'une révision de budget, en ajout seul. Jamais
 * chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "montant_budget")
@IdClass(MontantBudgetJpa.Cle.class)
public class MontantBudgetJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID budgetId;

    @Id
    private int revision;

    @Id
    private int mois;

    private BigDecimal montant;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID budgetId, int revision, int mois) implements Serializable {
    }

    protected MontantBudgetJpa() {
    }
}
