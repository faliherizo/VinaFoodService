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
 * Entité JPA de {@code finance.previsionnel_saisi} (ADR 0189) : prévisionnel hebdomadaire saisi, en ajout seul : la saisie la
 * plus récente fait foi. Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Immutable
@Table(schema = "finance", name = "previsionnel_saisi")
@IdClass(PrevisionnelSaisiJpa.Cle.class)
public class PrevisionnelSaisiJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID siteId;

    @Id
    private LocalDate lundi;

    @Id
    private Instant saisiLe;

    private String semaine;

    private BigDecimal montant;

    private String saisiPar;

    /** Prestataire de la personne qui a saisi (ADR 0195) ; nul pour le donneur d'ordre et les saisies antérieures. */
    private UUID prestataireId;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID siteId, LocalDate lundi, Instant saisiLe) implements Serializable {
    }

    protected PrevisionnelSaisiJpa() {
    }
}
