package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité JPA de {@code approvisionnement.ligne_commande} (ADR 0009, 0189) : instantané d'une ligne à la préparation, inséré par
 * {@code persist} ; seule la quantité commandée change, par une mise à jour HQL, tant que la commande est un brouillon.
 */
@Entity
@Table(schema = "approvisionnement", name = "ligne_commande")
@IdClass(LigneCommandeJpa.Cle.class)
public class LigneCommandeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "commande_id")
    private UUID commandeId;

    @Id
    @Column(name = "denree_id")
    private UUID denreeId;

    @Column(name = "denree_nom", nullable = false)
    private String denreeNom;

    @Column(name = "unite_id", nullable = false)
    private UUID uniteId;

    @Column(name = "article_id", nullable = false)
    private UUID articleId;

    @Column(name = "code_produit", nullable = false)
    private String codeProduit;

    @Column(name = "format", nullable = false)
    private String format;

    @Column(name = "facteur", nullable = false)
    private BigDecimal facteur;

    @Column(name = "besoin_menus", nullable = false)
    private BigDecimal besoinMenus;

    @Column(name = "stock", nullable = false)
    private BigDecimal stock;

    @Column(name = "en_attente", nullable = false)
    private BigDecimal enAttente;

    @Column(name = "proposee", nullable = false)
    private BigDecimal proposee;

    @Column(name = "commandee", nullable = false)
    private BigDecimal commandee;

    @Column(name = "prix", nullable = false)
    private BigDecimal prix;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID commandeId, UUID denreeId) implements Serializable {
    }

    /** Nom figé de la denrée et son unité principale. */
    public record Denree(String nom, UUID uniteId) {
    }

    /** Article retenu : identifiant, code produit, format et facteur de conversion. */
    public record Article(UUID articleId, String codeProduit, String format, BigDecimal facteur) {
    }

    /** Besoin des menus, stock et quantité en attente au calcul ; quantités proposée et commandée, prix convenu. */
    public record Quantites(BigDecimal besoinMenus, BigDecimal stock, BigDecimal enAttente, BigDecimal proposee, BigDecimal commandee,
                            BigDecimal prix) {
    }

    protected LigneCommandeJpa() {
    }

    public LigneCommandeJpa(Cle cle, Denree denree, Article article, Quantites quantites) {
        this.locataireId = cle.locataireId();
        this.commandeId = cle.commandeId();
        this.denreeId = cle.denreeId();
        this.denreeNom = denree.nom();
        this.uniteId = denree.uniteId();
        this.articleId = article.articleId();
        this.codeProduit = article.codeProduit();
        this.format = article.format();
        this.facteur = article.facteur();
        this.besoinMenus = quantites.besoinMenus();
        this.stock = quantites.stock();
        this.enAttente = quantites.enAttente();
        this.proposee = quantites.proposee();
        this.commandee = quantites.commandee();
        this.prix = quantites.prix();
    }

    public UUID denreeId() {
        return denreeId;
    }

    public String denreeNom() {
        return denreeNom;
    }

    public UUID uniteId() {
        return uniteId;
    }

    public UUID articleId() {
        return articleId;
    }

    public String codeProduit() {
        return codeProduit;
    }

    public String format() {
        return format;
    }

    public BigDecimal facteur() {
        return facteur;
    }

    public BigDecimal besoinMenus() {
        return besoinMenus;
    }

    public BigDecimal stock() {
        return stock;
    }

    public BigDecimal enAttente() {
        return enAttente;
    }

    public BigDecimal proposee() {
        return proposee;
    }

    public BigDecimal commandee() {
        return commandee;
    }

    public BigDecimal prix() {
        return prix;
    }
}
