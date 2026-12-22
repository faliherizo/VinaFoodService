package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code inventaire.ligne_comptage} (ADR 0009, 0189) : insérée à compter par {@code persist} ; le compte s'écrit par
 * {@code insert … on conflict do update} HQL sur les seules colonnes accordées au rôle applicatif. Lue par projections.
 *
 * <p>Elle n'est pas {@code @Immutable}, puisque le compte change, mais n'est jamais chargée en session pour être modifiée : la session en
 * réécrirait toutes les colonnes, que le {@code GRANT UPDATE} par colonne refuse (guide 07, « Droits par colonne »).
 */
@Entity
@Table(schema = "inventaire", name = "ligne_comptage")
@IdClass(LigneComptageJpa.Cle.class)
public class LigneComptageJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID priseId;

    @Id
    private UUID denreeId;

    private BigDecimal quantite;

    private boolean estConfirmee;

    private String compteePar;

    private Instant compteeLe;

    private BigDecimal theorique;

    private BigDecimal ecart;

    /** Clé composée : tenant, prise et denrée. */
    public record Cle(UUID locataireId, UUID priseId, UUID denreeId) implements Serializable {
    }

    protected LigneComptageJpa() {
    }

    /** Ligne à compter : ni quantité, ni compte, ni écart. */
    public LigneComptageJpa(Cle cle) {
        this.locataireId = cle.locataireId();
        this.priseId = cle.priseId();
        this.denreeId = cle.denreeId();
    }
}
