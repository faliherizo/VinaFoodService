package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Entité JPA de {@code tarification.ligne_liste_prix} (ADR 0009). Une ligne n'est jamais supprimée ; seuls son statut et son
 * examen changent (droits SQL par colonne).
 */
@Entity
@Table(schema = "tarification", name = "ligne_liste_prix")
@IdClass(LignePrixJpa.Cle.class)
public class LignePrixJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "liste_id")
    private UUID listeId;

    @Id
    private int numero;

    @Column(name = "code_produit", nullable = false, updatable = false)
    private String codeProduit;

    @Column(name = "prix_saisi", nullable = false, updatable = false)
    private String prixSaisi;

    @Column(name = "article_id", updatable = false)
    private UUID articleId;

    @Column(name = "denree_id", updatable = false)
    private UUID denreeId;

    @Column(updatable = false)
    private String designation;

    @Column(updatable = false)
    private String format;

    @Column(updatable = false)
    private BigDecimal prix;

    @Column(name = "ancien_prix", updatable = false)
    private BigDecimal ancienPrix;

    @Column(updatable = false)
    private BigDecimal variation;

    @Column(nullable = false)
    private String statut;

    private String motif;

    @Column(name = "examine_par")
    private String examinePar;

    @Column(name = "examine_le")
    private Instant examineLe;

    /** Clé composée : tenant, liste et numéro de ligne. */
    public record Cle(UUID locataireId, UUID listeId, int numero) implements Serializable {
    }

    /** Code produit et prix tels que saisis. */
    public record Saisie(String codeProduit, String prixSaisi) {
    }

    /** Article reconnu, prix, ancien prix et variation ; absent pour une ligne en erreur. */
    public record Reconnaissance(UUID articleId, UUID denreeId, String designation, String format, BigDecimal prix,
                                 BigDecimal ancienPrix, BigDecimal variation) {
    }

    /** Décision d'examen : motif d'un rejet (sinon nul), auteur et instant. */
    public record Examen(String motif, String par, Instant le) {
    }

    protected LignePrixJpa() {
    }

    public LignePrixJpa(Cle cle, Saisie saisie, Optional<Reconnaissance> reconnaissance, String statut) {
        this.locataireId = cle.locataireId();
        this.listeId = cle.listeId();
        this.numero = cle.numero();
        this.codeProduit = saisie.codeProduit();
        this.prixSaisi = saisie.prixSaisi();
        this.statut = statut;
        reconnaissance.ifPresent(this::reconnaitre);
    }

    private void reconnaitre(Reconnaissance reconnue) {
        this.articleId = reconnue.articleId();
        this.denreeId = reconnue.denreeId();
        this.designation = reconnue.designation();
        this.format = reconnue.format();
        this.prix = reconnue.prix();
        this.ancienPrix = reconnue.ancienPrix();
        this.variation = reconnue.variation();
    }

    public void examiner(String decision, Examen examen) {
        this.statut = decision;
        this.motif = examen.motif();
        this.examinePar = examen.par();
        this.examineLe = examen.le();
    }

    public int numero() {
        return numero;
    }

    public Saisie saisie() {
        return new Saisie(codeProduit, prixSaisi);
    }

    public Optional<Reconnaissance> reconnaissance() {
        return Optional.ofNullable(articleId).map(article -> new Reconnaissance(article, denreeId, designation, format, prix,
                ancienPrix, variation));
    }

    public String statut() {
        return statut;
    }

    public Optional<Examen> examen() {
        return Optional.ofNullable(examinePar).map(par -> new Examen(motif, par, examineLe));
    }
}
