package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.revision_budget} (ADR 0189) : révision d'un budget, en ajout seul ; seule l'approbation s'écrit
 * ensuite (droits par colonne). Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 * Pas {@code @Immutable} : l'approbation est une instruction {@code update} HQL, que Hibernate refuse ou signale sur une entité
 * immuable ({@code hibernate.query.immutable_entity_update_query_handling_mode}).
 */
@Entity
@Table(schema = "finance", name = "revision_budget")
@IdClass(RevisionBudgetJpa.Cle.class)
public class RevisionBudgetJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID budgetId;

    @Id
    private int numero;

    private BigDecimal montantAnnuel;

    private String saisiePar;

    private Instant saisieLe;

    private String approuveePar;

    private Instant approuveeLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID budgetId, int numero) implements Serializable {
    }

    protected RevisionBudgetJpa() {
    }
}
