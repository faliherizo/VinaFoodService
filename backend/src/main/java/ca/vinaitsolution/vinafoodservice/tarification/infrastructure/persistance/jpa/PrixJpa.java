package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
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
 * Entité JPA de {@code tarification.prix} : un prix en ajout seul (ADR 0112), rattaché à la ligne qui l'a appliqué. Le rôle
 * applicatif n'a ni {@code UPDATE} ni {@code DELETE} sur la table ; le rang est attribué par la base.
 */
@Entity
@Table(schema = "tarification", name = "prix")
@IdClass(PrixJpa.Cle.class)
public class PrixJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "article_id", nullable = false, updatable = false)
    private UUID articleId;

    @Column(name = "fournisseur_id", nullable = false, updatable = false)
    private UUID fournisseurId;

    @Column(name = "denree_id", nullable = false, updatable = false)
    private UUID denreeId;

    @Column(nullable = false, updatable = false)
    private BigDecimal montant;

    @Column(name = "en_vigueur_le", nullable = false, updatable = false)
    private LocalDate enVigueurLe;

    @Column(nullable = false, updatable = false)
    private String source;

    @Column(name = "liste_id", nullable = false, updatable = false)
    private UUID listeId;

    @Column(name = "numero_ligne", nullable = false, updatable = false)
    private int numeroLigne;

    @Column(name = "cree_par", nullable = false, updatable = false)
    private String creePar;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe;

    /** Rang d'ajout, attribué par la base (identité) : départage deux prix entrés en vigueur le même jour. */
    @Column(insertable = false, updatable = false)
    private Long rang;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Article, fournisseur et denrée. */
    public record Article(UUID articleId, UUID fournisseurId, UUID denreeId) {
    }

    /** Montant, date d'entrée en vigueur et source. */
    public record Valeur(BigDecimal montant, LocalDate enVigueurLe, String source) {
    }

    /** Liste et ligne d'origine, auteur et instant de l'ajout. */
    public record Origine(UUID listeId, int numeroLigne, String par, Instant le) {
    }

    protected PrixJpa() {
    }

    public PrixJpa(Cle cle, Article article, Valeur valeur, Origine origine) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.articleId = article.articleId();
        this.fournisseurId = article.fournisseurId();
        this.denreeId = article.denreeId();
        this.montant = valeur.montant();
        this.enVigueurLe = valeur.enVigueurLe();
        this.source = valeur.source();
        this.listeId = origine.listeId();
        this.numeroLigne = origine.numeroLigne();
        this.creePar = origine.par();
        this.creeLe = origine.le();
    }

    public BigDecimal montant() {
        return montant;
    }
}
