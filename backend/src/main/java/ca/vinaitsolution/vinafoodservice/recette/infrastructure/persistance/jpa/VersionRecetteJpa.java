package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderBy;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.ListIndexBase;

import java.io.Serializable;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entité JPA de {@code recette.version_recette} (clé {@code (locataire_id, recette_id, numero)}) et de ses lignes : ingrédients,
 * étapes et ustensiles en collections ordonnées (index à partir de 1). Seul un brouillon voit son contenu changer ; les
 * déclencheurs de la base refusent toute autre écriture (ADR 0113).
 */
@Entity
@Table(schema = "recette", name = "version_recette")
@IdClass(VersionRecetteJpa.Cle.class)
public class VersionRecetteJpa {

    private static final int LOT = 100;
    private static final String LOCATAIRE = "locataire_id";
    private static final String RECETTE = "recette_id";
    private static final String NUMERO_VERSION = "numero_version";

    @Id
    @Column(name = LOCATAIRE)
    private UUID locataireId;

    @Id
    @Column(name = RECETTE)
    private UUID recetteId;

    @Id
    private int numero;

    @Column(nullable = false)
    private String etat;

    @Embedded
    private ContenuVersionJpa contenu;

    @Column(name = "creee_le", nullable = false, updatable = false)
    private Instant creeeLe;

    @Column(name = "activee_le")
    private Instant activeeLe;

    @Column(name = "remplacee_le")
    private Instant remplaceeLe;

    @ElementCollection
    @BatchSize(size = LOT)
    @OrderColumn(name = "rang")
    @ListIndexBase(1)
    @CollectionTable(schema = "recette", name = "ingredient", joinColumns = {
            @JoinColumn(name = LOCATAIRE, referencedColumnName = LOCATAIRE),
            @JoinColumn(name = RECETTE, referencedColumnName = RECETTE),
            @JoinColumn(name = NUMERO_VERSION, referencedColumnName = "numero")})
    private List<IngredientJpa> ingredients = new ArrayList<>();

    // Sac trié : un brouillon dont les substituts changent les réécrit tous (au plus 600 lignes), sinon aucune écriture.
    @ElementCollection
    @BatchSize(size = LOT)
    @OrderBy("rang, ordre")
    @CollectionTable(schema = "recette", name = "substitut", joinColumns = {
            @JoinColumn(name = LOCATAIRE, referencedColumnName = LOCATAIRE),
            @JoinColumn(name = RECETTE, referencedColumnName = RECETTE),
            @JoinColumn(name = NUMERO_VERSION, referencedColumnName = "numero")})
    private List<SubstitutJpa> substituts = new ArrayList<>();

    @ElementCollection
    @BatchSize(size = LOT)
    @OrderColumn(name = "numero")
    @ListIndexBase(1)
    @Column(name = "texte", nullable = false)
    @CollectionTable(schema = "recette", name = "etape", joinColumns = {
            @JoinColumn(name = LOCATAIRE, referencedColumnName = LOCATAIRE),
            @JoinColumn(name = RECETTE, referencedColumnName = RECETTE),
            @JoinColumn(name = NUMERO_VERSION, referencedColumnName = "numero")})
    private List<String> etapes = new ArrayList<>();

    @ElementCollection
    @BatchSize(size = LOT)
    @OrderColumn(name = "rang")
    @ListIndexBase(1)
    @CollectionTable(schema = "recette", name = "ustensile_version", joinColumns = {
            @JoinColumn(name = LOCATAIRE, referencedColumnName = LOCATAIRE),
            @JoinColumn(name = RECETTE, referencedColumnName = RECETTE),
            @JoinColumn(name = NUMERO_VERSION, referencedColumnName = "numero")})
    private List<UstensileVersionJpa> ustensiles = new ArrayList<>();

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID recetteId, int numero) implements Serializable {
    }

    /** État et instants de la version. */
    public record Cycle(String etat, Instant creeeLe, Instant activeeLe, Instant remplaceeLe) {
    }

    /** Lignes de la version. */
    public record Lignes(List<IngredientJpa> ingredients, List<SubstitutJpa> substituts, List<String> etapes,
                         List<UstensileVersionJpa> ustensiles) {
    }

    protected VersionRecetteJpa() {
    }

    public VersionRecetteJpa(Cle cle, Cycle cycle, ContenuVersionJpa contenu, Lignes lignes) {
        this.locataireId = cle.locataireId();
        this.recetteId = cle.recetteId();
        this.numero = cle.numero();
        this.creeeLe = cycle.creeeLe();
        passer(cycle);
        actualiser(contenu, lignes);
    }

    /** Recopie l'état et les instants d'une version plus récente. */
    public final void passer(Cycle cycle) {
        this.etat = cycle.etat();
        this.activeeLe = cycle.activeeLe();
        this.remplaceeLe = cycle.remplaceeLe();
    }

    /** Recopie le contenu et les lignes d'un brouillon (les listes gérées sont mises à jour sur place). */
    public final void actualiser(ContenuVersionJpa nouveau, Lignes lignes) {
        this.contenu = nouveau;
        remplacer(ingredients, lignes.ingredients());
        remplacer(substituts, lignes.substituts());
        remplacer(etapes, lignes.etapes());
        remplacer(ustensiles, lignes.ustensiles());
    }

    private static <T> void remplacer(List<T> geree, List<T> nouvelle) {
        if (!geree.equals(nouvelle)) {
            geree.clear();
            geree.addAll(nouvelle);
        }
    }

    public Cle cle() {
        return new Cle(locataireId, recetteId, numero);
    }

    public Cycle cycle() {
        return new Cycle(etat, creeeLe, activeeLe, remplaceeLe);
    }

    public ContenuVersionJpa contenu() {
        return contenu;
    }

    public Lignes lignes() {
        return new Lignes(List.copyOf(ingredients), List.copyOf(substituts), List.copyOf(etapes), List.copyOf(ustensiles));
    }
}
