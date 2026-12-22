package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.budget} (ADR 0189) : en-tête d'un budget par site, exercice et prestataire (VF-22, VF-45), inséré
 * une fois ({@code on conflict do nothing} sur l'unicité du site, de l'exercice et du prestataire), suivi sur la version lue.
 * Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "budget")
@IdClass(BudgetJpa.Cle.class)
public class BudgetJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID siteId;

    private UUID prestataireId;

    private String prestataireNom;

    private int exercice;

    private String devise;

    private int revisionCourante;

    private long version;

    private String modifiePar;

    private Instant modifieLe;

    private LocalDate periodeDu;

    private LocalDate periodeAu;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected BudgetJpa() {
    }
}
