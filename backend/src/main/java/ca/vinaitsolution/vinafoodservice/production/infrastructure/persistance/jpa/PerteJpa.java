package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code production.perte} (ADR 0009) : registre en ajout seul, une correction est une nouvelle ligne. */
@Entity
@Table(schema = "production", name = "perte")
public class PerteJpa {

    @Id
    private UUID id;

    private UUID locataireId;

    private UUID siteId;

    private LocalDate jour;

    private UUID typeRepasId;

    private String objetNature;

    private UUID objetId;

    private String objetNom;

    private BigDecimal quantite;

    private UUID uniteId;

    private UUID categorieId;

    private UUID causeId;

    private UUID lieuId;

    private String commentaire;

    private BigDecimal valeur;

    private boolean valeurPartielle;

    private boolean depassementConfirme;

    private UUID corrigeId;

    private String motifCorrection;

    private String saisiePar;

    private Instant saisieLe;

    protected PerteJpa() {
    }

    /** Identifiants, site, jour et repas facultatif. */
    public record Cle(UUID id, UUID locataireId, UUID siteId, LocalDate jour, UUID typeRepasId) {
    }

    /** Objet perdu, son nom, sa quantité et son unité (nulle pour un mets). */
    public record Objet(String nature, UUID id, String nom, BigDecimal quantite, UUID uniteId) {
    }

    /** Catégorie, cause, lieu et commentaire. */
    public record Classement(UUID categorieId, UUID causeId, UUID lieuId, String commentaire) {
    }

    /** Valeur, dépassement confirmé, correction et saisie. */
    public record Suivi(BigDecimal valeur, boolean valeurPartielle, boolean depassementConfirme, UUID corrigeId,
                        String motifCorrection, String saisiePar, Instant saisieLe) {
    }

    public PerteJpa(Cle cle, Objet objet, Classement classement, Suivi suivi) {
        this.id = cle.id();
        this.locataireId = cle.locataireId();
        this.siteId = cle.siteId();
        this.jour = cle.jour();
        this.typeRepasId = cle.typeRepasId();
        this.objetNature = objet.nature();
        this.objetId = objet.id();
        this.objetNom = objet.nom();
        this.quantite = objet.quantite();
        this.uniteId = objet.uniteId();
        this.categorieId = classement.categorieId();
        this.causeId = classement.causeId();
        this.lieuId = classement.lieuId();
        this.commentaire = classement.commentaire();
        appliquer(suivi);
    }

    private void appliquer(Suivi suivi) {
        this.valeur = suivi.valeur();
        this.valeurPartielle = suivi.valeurPartielle();
        this.depassementConfirme = suivi.depassementConfirme();
        this.corrigeId = suivi.corrigeId();
        this.motifCorrection = suivi.motifCorrection();
        this.saisiePar = suivi.saisiePar();
        this.saisieLe = suivi.saisieLe();
    }

    public Cle cle() {
        return new Cle(id, locataireId, siteId, jour, typeRepasId);
    }

    public Objet objet() {
        return new Objet(objetNature, objetId, objetNom, quantite, uniteId);
    }

    public Classement classement() {
        return new Classement(categorieId, causeId, lieuId, commentaire);
    }

    public Suivi suivi() {
        return new Suivi(valeur, valeurPartielle, depassementConfirme, corrigeId, motifCorrection, saisiePar, saisieLe);
    }
}
