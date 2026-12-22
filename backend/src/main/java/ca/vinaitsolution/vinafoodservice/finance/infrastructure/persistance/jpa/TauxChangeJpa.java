package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.taux_change} (ADR 0189) : taux de change daté du tenant (VF-44 ; ADR 0172), en ajout seul. Jamais
 * chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Immutable
@Table(schema = "finance", name = "taux_change")
@IdClass(TauxChangeJpa.Cle.class)
public class TauxChangeJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String devise;

    private LocalDate dateEffet;

    private BigDecimal taux;

    private String source;

    private String saisiPar;

    private Instant saisiLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected TauxChangeJpa() {
    }
}
