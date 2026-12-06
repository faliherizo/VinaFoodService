package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Entité JPA de {@code menu.decision_recommandation} (ADR 0009, 0143) : décisions sur les recommandations, en ajout seul. */
@Entity
@Immutable
@Table(schema = "menu", name = "decision_recommandation")
@IdClass(DecisionRecommandationJpa.Cle.class)
public class DecisionRecommandationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "cycle_id", nullable = false)
    private UUID cycleId;

    @Column(nullable = false)
    private String cle;

    @Embedded
    private Proposee proposee;

    @Embedded
    private Verdict verdict;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Proposition telle que présentée : stratégie, repas, mets, surplus, gain et facteurs (codes et valeurs, au même rang). */
    @Embeddable
    public record Proposee(String strategie, int jour, @Column(name = "type_repas_id") UUID typeRepasId,
                           @Column(name = "date_service") LocalDate dateService, @Column(name = "remplace_id") UUID remplaceId,
                           @Column(name = "remplace_nom") String remplaceNom, @Column(name = "propose_id") UUID proposeId,
                           @Column(name = "propose_nom") String proposeNom, @Column(name = "surplus_id") UUID surplusId, BigDecimal gain,
                           @JdbcTypeCode(SqlTypes.ARRAY) @Column(name = "facteurs_codes") List<String> facteursCodes,
                           @JdbcTypeCode(SqlTypes.ARRAY) @Column(name = "facteurs_valeurs") List<String> facteursValeurs) {
    }

    /** Décision, motif, version du cycle qui en résulte, sujet de la personne et instant. */
    @Embeddable
    public record Verdict(String decision, String motif, @Column(name = "version_cycle") long versionCycle,
                          @Column(name = "decide_par") String decidePar, @Column(name = "decide_le") Instant decideLe) {
    }

    protected DecisionRecommandationJpa() {
    }

    public DecisionRecommandationJpa(Cle cle, UUID cycleId, String cleProposition, Contenu contenu) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.cycleId = cycleId;
        this.cle = cleProposition;
        this.proposee = contenu.proposee();
        this.verdict = contenu.verdict();
    }

    /** Proposition et verdict. */
    public record Contenu(Proposee proposee, Verdict verdict) {
    }

    public UUID id() {
        return id;
    }

    public Proposee proposee() {
        return proposee;
    }

    public Verdict verdict() {
        return verdict;
    }
}
