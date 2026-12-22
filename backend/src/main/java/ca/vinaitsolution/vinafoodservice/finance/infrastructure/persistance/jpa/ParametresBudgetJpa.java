package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.parametres_budget} (ADR 0189) : seuils d'alerte des budgets, une ligne par tenant écrite sur la
 * version lue. Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "parametres_budget")
public class ParametresBudgetJpa {

    @Id
    private UUID locataireId;

    private BigDecimal seuilAvertissement;

    private BigDecimal seuilCritique;

    private long version;

    private String modifiePar;

    private Instant modifieLe;

    protected ParametresBudgetJpa() {
    }
}
