package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/** Entité JPA de {@code tarification.prix_convenu} : prix convenu d'un article dans un contrat, en ajout seul (rang d'ajout). */
@Entity
@Table(schema = "tarification", name = "prix_convenu")
@IdClass(PrixConvenuJpa.Cle.class)
public class PrixConvenuJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "contrat_id")
    private UUID contratId;

    @Id
    @Column(name = "article_id")
    private UUID articleId;

    @Column(nullable = false, updatable = false)
    private int rang;

    @Column(name = "denree_id", nullable = false, updatable = false)
    private UUID denreeId;

    @Column(name = "code_produit", nullable = false, updatable = false)
    private String codeProduit;

    @Column(nullable = false, updatable = false)
    private String designation;

    @Column(nullable = false, updatable = false)
    private String format;

    @Column(nullable = false, updatable = false)
    private BigDecimal prix;

    @Column(nullable = false, updatable = false)
    private BigDecimal tolerance;

    /** Clé composée : tenant, contrat et article. */
    public record Cle(UUID locataireId, UUID contratId, UUID articleId) implements Serializable {
    }

    /** Denrée, code produit, désignation et format de l'article reconnu. */
    public record Article(UUID denreeId, String codeProduit, String designation, String format) {
    }

    /** Prix et tolérance convenus. */
    public record Conditions(BigDecimal prix, BigDecimal tolerance) {
    }

    protected PrixConvenuJpa() {
    }

    public PrixConvenuJpa(Cle cle, int rang, Article article, Conditions conditions) {
        this.locataireId = cle.locataireId();
        this.contratId = cle.contratId();
        this.articleId = cle.articleId();
        this.rang = rang;
        this.denreeId = article.denreeId();
        this.codeProduit = article.codeProduit();
        this.designation = article.designation();
        this.format = article.format();
        this.prix = conditions.prix();
        this.tolerance = conditions.tolerance();
    }

    public UUID articleId() {
        return articleId;
    }

    public Article article() {
        return new Article(denreeId, codeProduit, designation, format);
    }

    public Conditions conditions() {
        return new Conditions(prix, tolerance);
    }
}
