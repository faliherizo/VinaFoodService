package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code approvisionnement.constat_reception} (ADR 0130, 0189), en ajout seul : chaque saisie d'un article prend le rang
 * suivant de sa denrée, le plus élevé fait foi.
 */
@Entity
@Table(schema = "approvisionnement", name = "constat_reception")
@IdClass(ConstatReceptionJpa.Cle.class)
public class ConstatReceptionJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID receptionId;

    @Id
    private UUID denreeId;

    @Id
    private int rang;

    private BigDecimal quantiteLivree;

    private BigDecimal quantiteRetournee;

    private UUID motifRetourId;

    private String substitution;

    private BigDecimal prixSubstitution;

    private Boolean substitutionAcceptee;

    private LocalDate peremptionLe;

    private String numeroLot;

    private UUID lieuId;

    private UUID substitutDenreeId;

    private String substitutNom;

    private UUID substitutUniteId;

    private UUID substitutArticleId;

    private String substitutCodeProduit;

    private String substitutFormat;

    private BigDecimal substitutFacteur;

    private BigDecimal substitutPrix;

    private String saisiPar;

    private Instant saisiLe;

    /** Clé composée : réception, denrée et rang de la saisie. */
    public record Cle(UUID locataireId, UUID receptionId, UUID denreeId, int rang) implements Serializable {
    }

    /** Quantités livrée et retournée, motif du retour (nul sans retour). */
    public record Quantites(BigDecimal livree, BigDecimal retournee, UUID motifRetourId) {
    }

    /**
     * Article livré à la place (nul sans substitution), son prix et son acceptation ; le produit d'une autre denrée, figé au constat
     * (nul pour une substitution décrite seulement, VF-91).
     */
    public record Substitution(String description, BigDecimal prix, Boolean acceptee, Produit produit) {

        /** Substitution décrite seulement. */
        public Substitution(String description, BigDecimal prix, Boolean acceptee) {
            this(description, prix, acceptee, null);
        }
    }

    /** Produit d'une autre denrée livré à la place (VF-91) : denrée, nom, unité, article, code, format, facteur et prix convenu. */
    public record Produit(UUID denreeId, String nom, UUID uniteId, Article article) {
    }

    /** Article du fournisseur substitué : identifiant, code, format, facteur et prix convenu. */
    public record Article(UUID id, String code, String format, Facteur prix) {
    }

    /** Facteur de l'unité de commande et prix convenu par unité de commande. */
    public record Facteur(BigDecimal facteur, BigDecimal prixConvenu) {
    }

    /** Péremption, numéro de lot du fournisseur et lieu de stockage (facultatifs), auteur et instant de la saisie. */
    public record Saisie(LocalDate peremptionLe, String numeroLot, UUID lieuId, Acte acte) {

        /** Saisie sans lieu. */
        public Saisie(LocalDate peremptionLe, String numeroLot, String par, Instant le) {
            this(peremptionLe, numeroLot, null, new Acte(par, le));
        }

        public String par() {
            return acte.par();
        }

        public Instant le() {
            return acte.le();
        }
    }

    /** Auteur et instant d'une saisie. */
    public record Acte(String par, Instant le) {
    }

    protected ConstatReceptionJpa() {
    }

    public ConstatReceptionJpa(Cle cle, Quantites quantites, Substitution substitution, Saisie saisie) {
        this.locataireId = cle.locataireId();
        this.receptionId = cle.receptionId();
        this.denreeId = cle.denreeId();
        this.rang = cle.rang();
        this.quantiteLivree = quantites.livree();
        this.quantiteRetournee = quantites.retournee();
        this.motifRetourId = quantites.motifRetourId();
        this.substitution = substitution.description();
        this.prixSubstitution = substitution.prix();
        this.substitutionAcceptee = substitution.acceptee();
        Produit produit = substitution.produit();
        if (produit != null) {
            this.substitutDenreeId = produit.denreeId();
            this.substitutNom = produit.nom();
            this.substitutUniteId = produit.uniteId();
            this.substitutArticleId = produit.article().id();
            this.substitutCodeProduit = produit.article().code();
            this.substitutFormat = produit.article().format();
            this.substitutFacteur = produit.article().prix().facteur();
            this.substitutPrix = produit.article().prix().prixConvenu();
        }
        this.lieuId = saisie.lieuId();
        this.peremptionLe = saisie.peremptionLe();
        this.numeroLot = saisie.numeroLot();
        this.saisiPar = saisie.par();
        this.saisiLe = saisie.le();
    }

    public UUID denreeId() {
        return denreeId;
    }

    public Quantites quantites() {
        return new Quantites(quantiteLivree, quantiteRetournee, motifRetourId);
    }

    public Substitution substitution() {
        Produit produit = substitutDenreeId == null ? null : new Produit(substitutDenreeId, substitutNom, substitutUniteId,
                new Article(substitutArticleId, substitutCodeProduit, substitutFormat, new Facteur(substitutFacteur, substitutPrix)));
        return new Substitution(substitution, prixSubstitution, substitutionAcceptee, produit);
    }

    public Saisie saisie() {
        return new Saisie(peremptionLe, numeroLot, lieuId, new Acte(saisiPar, saisiLe));
    }
}
