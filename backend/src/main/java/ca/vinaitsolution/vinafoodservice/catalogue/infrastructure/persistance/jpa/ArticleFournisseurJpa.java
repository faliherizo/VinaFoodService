package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité JPA de {@code catalogue.article_fournisseur}, enfant de la denrée. Un article n'est jamais supprimé : ses prix s'y
 * rattacheront (VF-03). C'est donc une entité mise à jour sur place, et non une collection d'éléments qu'Hibernate effacerait puis
 * réinsérerait ; le rôle applicatif n'a ni {@code DELETE} sur la table, ni {@code UPDATE} sur le tenant, le fournisseur et le code
 * produit.
 */
@Entity
@Table(schema = "catalogue", name = "article_fournisseur")
public class ArticleFournisseurJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "fournisseur_id", nullable = false, updatable = false)
    private UUID fournisseurId;

    @Column(name = "code_produit", nullable = false, updatable = false)
    private String codeProduit;

    @Column(nullable = false)
    private String format;

    @Column(name = "unite_commande_id", nullable = false)
    private UUID uniteCommandeId;

    @Column(nullable = false)
    private BigDecimal facteur;

    @Column(name = "est_actif", nullable = false)
    private boolean estActif;

    protected ArticleFournisseurJpa() {
    }

    /** Fournisseur et son code produit. */
    public record Produit(UUID fournisseurId, String codeProduit) {
    }

    /** Format, unité de commande, facteur et état. */
    public record Conditionnement(String format, UUID uniteCommandeId, BigDecimal facteur, boolean estActif) {
    }

    public ArticleFournisseurJpa(UUID locataireId, UUID id, Produit produit, Conditionnement conditionnement) {
        this.locataireId = locataireId;
        this.id = id;
        this.fournisseurId = produit.fournisseurId();
        this.codeProduit = produit.codeProduit();
        this.format = conditionnement.format();
        this.uniteCommandeId = conditionnement.uniteCommandeId();
        this.facteur = conditionnement.facteur();
        this.estActif = conditionnement.estActif();
    }

    public UUID id() {
        return id;
    }

    public UUID fournisseurId() {
        return fournisseurId;
    }

    public String codeProduit() {
        return codeProduit;
    }

    public String format() {
        return format;
    }

    public UUID uniteCommandeId() {
        return uniteCommandeId;
    }

    public BigDecimal facteur() {
        return facteur;
    }

    public boolean estActif() {
        return estActif;
    }

    /** Identité de l'entité : son identifiant, attribué par le domaine et jamais changé. */
    @Override
    public boolean equals(Object autre) {
        return autre instanceof ArticleFournisseurJpa article && id.equals(article.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }
}
