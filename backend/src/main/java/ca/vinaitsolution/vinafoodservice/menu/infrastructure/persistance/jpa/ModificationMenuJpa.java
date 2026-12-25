package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Entité JPA de {@code menu.modification_menu} (ADR 0009) : historique en ajout seul des remplacements de repas (EF-27). */
@Entity
@Immutable
@Table(schema = "menu", name = "modification_menu")
@IdClass(ModificationMenuJpa.Cle.class)
public class ModificationMenuJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "cycle_id", nullable = false)
    private UUID cycleId;

    @Column(nullable = false)
    private int jour;

    @Column(name = "type_repas_id", nullable = false)
    private UUID typeRepasId;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<UUID> avant;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(nullable = false)
    private List<UUID> apres;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variantes_avant_recettes", nullable = false)
    private List<UUID> variantesAvantRecettes;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variantes_avant_rangs", nullable = false)
    private List<Integer> variantesAvantRangs;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variantes_avant_denrees", nullable = false)
    private List<UUID> variantesAvantDenrees;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variantes_apres_recettes", nullable = false)
    private List<UUID> variantesApresRecettes;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variantes_apres_rangs", nullable = false)
    private List<Integer> variantesApresRangs;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "variantes_apres_denrees", nullable = false)
    private List<UUID> variantesApresDenrees;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "recommandes_ecartes", nullable = false)
    private List<UUID> recommandesEcartes;

    private String motif;

    @Column(nullable = false)
    private String auteur;

    @Column(nullable = false)
    private Instant le;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Choix avant et après, mets recommandés écartés (VF-90), motif, auteur et instant. */
    public record Changement(List<UUID> avant, List<UUID> apres, List<UUID> recommandesEcartes, Optional<String> motif, String auteur,
                             Instant le) {
    }

    /** Variantes servies avant et après (VF-89). */
    public record Variantes(VariantesColonnesJpa avant, VariantesColonnesJpa apres) {

        public static final Variantes AUCUNE = new Variantes(VariantesColonnesJpa.AUCUNE, VariantesColonnesJpa.AUCUNE);
    }

    protected ModificationMenuJpa() {
    }

    /** Remplacement du repas désigné, sous cet identifiant, et variantes servies avant et après. */
    public ModificationMenuJpa(UUID id, RepasCycleJpa.Cle repas, Changement changement, Variantes variantes) {
        this.locataireId = repas.locataireId();
        this.id = id;
        this.cycleId = repas.cycleId();
        this.jour = repas.jour();
        this.typeRepasId = repas.typeRepasId();
        this.avant = List.copyOf(changement.avant());
        this.apres = List.copyOf(changement.apres());
        this.recommandesEcartes = List.copyOf(changement.recommandesEcartes());
        this.variantesAvantRecettes = variantes.avant().recettes();
        this.variantesAvantRangs = variantes.avant().rangs();
        this.variantesAvantDenrees = variantes.avant().denrees();
        this.variantesApresRecettes = variantes.apres().recettes();
        this.variantesApresRangs = variantes.apres().rangs();
        this.variantesApresDenrees = variantes.apres().denrees();
        this.motif = changement.motif().orElse(null);
        this.auteur = changement.auteur();
        this.le = changement.le();
    }

    public int jour() {
        return jour;
    }

    public UUID typeRepasId() {
        return typeRepasId;
    }

    public Changement changement() {
        return new Changement(avant, apres, recommandesEcartes, Optional.ofNullable(motif), auteur, le);
    }

    public Variantes variantes() {
        return new Variantes(new VariantesColonnesJpa(variantesAvantRecettes, variantesAvantRangs, variantesAvantDenrees),
                new VariantesColonnesJpa(variantesApresRecettes, variantesApresRangs, variantesApresDenrees));
    }
}
