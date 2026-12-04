package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Entité JPA de {@code catalogue.denree} (ADR 0009), avec ses allergènes, nutriments et conversions en collections d'éléments
 * (remplacées en bloc) et ses articles en entités filles, mises à jour sur place et jamais supprimées. La clé primaire en base reste {@code (locataire_id, id)} ; l'entité est identifiée par {@code id} et les requêtes
 * filtrent {@code locataireId}. Les collections se chargent par lots ({@link BatchSize}) : une page de la liste coûte une requête
 * par collection, et non une par denrée.
 */
@Entity
@Table(schema = "catalogue", name = "denree")
public class DenreeJpa {

    private static final int LOT = 100;

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "unite_principale_id", nullable = false, updatable = false)
    private UUID unitePrincipaleId;

    @Column(nullable = false)
    private String code;

    @Column(nullable = false)
    private String nom;

    @Column(name = "categorie_id", nullable = false)
    private UUID categorieId;

    @Column(name = "est_active", nullable = false)
    private boolean estActive;

    @Column(name = "base_nutritive")
    private String baseNutritive;

    @Column(name = "portion_valeur")
    private BigDecimal portionValeur;

    @Column(name = "portion_unite_id")
    private UUID portionUniteId;

    @Column(name = "source_valeurs")
    private String sourceValeurs;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    @ElementCollection
    @BatchSize(size = LOT)
    @CollectionTable(schema = "catalogue", name = "allergene_denree", joinColumns = @JoinColumn(name = "denree_id"))
    private Set<AllergeneDenreeJpa> allergenes = new HashSet<>();

    @ElementCollection
    @BatchSize(size = LOT)
    @CollectionTable(schema = "catalogue", name = "nutriment_denree", joinColumns = @JoinColumn(name = "denree_id"))
    private Set<NutrimentDenreeJpa> nutriments = new HashSet<>();

    @ElementCollection
    @BatchSize(size = LOT)
    @CollectionTable(schema = "catalogue", name = "conversion_unite", joinColumns = @JoinColumn(name = "denree_id"))
    private Set<ConversionUniteJpa> conversions = new HashSet<>();

    @OneToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @BatchSize(size = LOT)
    @JoinColumn(name = "denree_id", nullable = false, updatable = false)
    private Set<ArticleFournisseurJpa> articles = new HashSet<>();

    protected DenreeJpa() {
    }

    /** Identifiants de la denrée, de son tenant et de son unité principale (fixés à la création). */
    public record Identite(UUID id, UUID locataireId, UUID unitePrincipaleId) {
    }

    /** Code, nom, catégorie, état et valeurs nutritives (base, portion, source ; base absente : aucune valeur déclarée). */
    public record Description(Fiche fiche, Nutrition nutrition) {
    }

    public record Fiche(String code, String nom, UUID categorieId, boolean estActive) {
    }

    public record Nutrition(String base, BigDecimal portionValeur, UUID portionUniteId, String source) {
    }

    /** Version courante, son auteur (sujet) et son instant (ADR 0040). */
    public record Suivi(long version, String modifiePar, Instant modifieLe) {
    }

    /** Lignes de l'agrégat. */
    public record Lignes(Set<AllergeneDenreeJpa> allergenes, Set<NutrimentDenreeJpa> nutriments, Set<ConversionUniteJpa> conversions,
                         Set<ArticleFournisseurJpa> articles) {
    }

    public DenreeJpa(Identite identite, Description description, Suivi suivi, Lignes lignes) {
        this.id = identite.id();
        this.locataireId = identite.locataireId();
        this.unitePrincipaleId = identite.unitePrincipaleId();
        this.code = description.fiche().code();
        this.nom = description.fiche().nom();
        this.categorieId = description.fiche().categorieId();
        this.estActive = description.fiche().estActive();
        this.baseNutritive = description.nutrition().base();
        this.portionValeur = description.nutrition().portionValeur();
        this.portionUniteId = description.nutrition().portionUniteId();
        this.sourceValeurs = description.nutrition().source();
        this.version = suivi.version();
        this.modifiePar = suivi.modifiePar();
        this.modifieLe = suivi.modifieLe();
        this.allergenes = new HashSet<>(lignes.allergenes());
        this.nutriments = new HashSet<>(lignes.nutriments());
        this.conversions = new HashSet<>(lignes.conversions());
        this.articles = new HashSet<>(lignes.articles());
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID unitePrincipaleId() {
        return unitePrincipaleId;
    }

    public Fiche fiche() {
        return new Fiche(code, nom, categorieId, estActive);
    }

    public Nutrition nutrition() {
        return new Nutrition(baseNutritive, portionValeur, portionUniteId, sourceValeurs);
    }

    public Suivi suivi() {
        return new Suivi(version, modifiePar, modifieLe);
    }

    public Set<AllergeneDenreeJpa> allergenes() {
        return allergenes;
    }

    public Set<NutrimentDenreeJpa> nutriments() {
        return nutriments;
    }

    public Set<ConversionUniteJpa> conversions() {
        return conversions;
    }

    public Set<ArticleFournisseurJpa> articles() {
        return articles;
    }
}
