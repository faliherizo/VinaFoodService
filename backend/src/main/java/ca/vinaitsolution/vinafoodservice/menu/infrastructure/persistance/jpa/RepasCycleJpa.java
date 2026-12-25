package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

/**
 * Entité JPA de {@code menu.repas_cycle} (ADR 0009) : choix ordonnés d'un repas d'un jour du cycle et variantes servies de ses mets
 * (VF-89), et mets placés par une recommandation acceptée (VF-90). Une ligne remplacée est supprimée puis insérée ; un repas sans
 * choix n'a pas de ligne.
 */
@Entity
@Table(schema = "menu", name = "repas_cycle")
@IdClass(RepasCycleJpa.Cle.class)
public class RepasCycleJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "cycle_id")
    private UUID cycleId;

    @Id
    private int jour;

    @Id
    @Column(name = "type_repas_id")
    private UUID typeRepasId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, updatable = false)
    private List<UUID> choix;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variante_recettes", nullable = false, updatable = false)
    private List<UUID> varianteRecettes;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variante_rangs", nullable = false, updatable = false)
    private List<Integer> varianteRangs;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variante_denrees", nullable = false, updatable = false)
    private List<UUID> varianteDenrees;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false, updatable = false)
    private List<UUID> recommandes;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID cycleId, int jour, UUID typeRepasId) implements Serializable {
    }

    protected RepasCycleJpa() {
    }

    /** Repas dont les mets sont servis selon les variantes données (VF-89), sans mets recommandé. */
    public RepasCycleJpa(Cle cle, List<UUID> choix, VariantesColonnesJpa variantes) {
        this(cle, choix, variantes, List.of());
    }

    /** Repas dont les mets sont servis selon les variantes données, et ceux qu'une recommandation acceptée y a placés (VF-90). */
    public RepasCycleJpa(Cle cle, List<UUID> choix, VariantesColonnesJpa variantes, List<UUID> recommandes) {
        this.locataireId = cle.locataireId();
        this.cycleId = cle.cycleId();
        this.jour = cle.jour();
        this.typeRepasId = cle.typeRepasId();
        this.choix = List.copyOf(choix);
        this.varianteRecettes = variantes.recettes();
        this.varianteRangs = variantes.rangs();
        this.varianteDenrees = variantes.denrees();
        this.recommandes = List.copyOf(recommandes);
    }

    public int jour() {
        return jour;
    }

    public UUID typeRepasId() {
        return typeRepasId;
    }

    public List<UUID> choix() {
        return List.copyOf(choix);
    }

    public List<UUID> recommandes() {
        return List.copyOf(recommandes);
    }

    public VariantesColonnesJpa variantes() {
        return new VariantesColonnesJpa(varianteRecettes, varianteRangs, varianteDenrees);
    }
}
