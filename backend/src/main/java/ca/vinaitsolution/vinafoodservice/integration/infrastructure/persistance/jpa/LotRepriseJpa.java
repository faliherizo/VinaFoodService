package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code integration.lot_reprise} (ADR 0009). Identité, type et dépôt sont figés ; l'état, les compteurs et le suivi
 * des applications changent à chaque application (droits SQL par colonne).
 */
@Entity
@Table(schema = "integration", name = "lot_reprise")
@IdClass(LotRepriseJpa.Cle.class)
public class LotRepriseJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private int numero;

    @Column(nullable = false, updatable = false)
    private String type;

    @Column(nullable = false, updatable = false)
    private boolean activer;

    @Column(name = "date_ouverture", updatable = false)
    private LocalDate dateOuverture;

    @Column(nullable = false)
    private String etat;

    @Column(nullable = false, updatable = false)
    private int lignes;

    @Column(name = "a_appliquer", nullable = false)
    private int aAppliquer;

    @Column(nullable = false)
    private int inchangees;

    @Column(nullable = false)
    private int appliquees;

    @Column(nullable = false)
    private int rejetees;

    @Column(name = "depose_par", nullable = false, updatable = false)
    private String deposePar;

    @Column(name = "depose_le", nullable = false, updatable = false)
    private Instant deposeLe;

    @Column(name = "applique_par")
    private String appliquePar;

    @Column(name = "applique_le")
    private Instant appliqueLe;

    @Column(nullable = false)
    private int applications;

    @Column(nullable = false)
    private long version;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Numéro, type de données, option d'activation et date d'ouverture ({@code null} si non saisie), figés au dépôt. */
    public record Demande(int numero, String type, boolean activer, LocalDate dateOuverture) {
    }

    /** Auteur (sujet) et instant d'un dépôt ou d'une application. */
    public record Trace(String par, Instant le) {
    }

    /** État et compteurs, déduits des verdicts par le domaine. */
    public record Etat(String etat, int lignes, int aAppliquer, int inchangees, int appliquees, int rejetees) {
    }

    /** Dernière application (absente : {@code null}), nombre d'applications et version. */
    public record Suivi(Trace application, int applications, long version) {
    }

    protected LotRepriseJpa() {
    }

    public LotRepriseJpa(Cle cle, Demande demande, Trace depot, Etat etat) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.numero = demande.numero();
        this.type = demande.type();
        this.activer = demande.activer();
        this.dateOuverture = demande.dateOuverture();
        this.deposePar = depot.par();
        this.deposeLe = depot.le();
        this.lignes = etat.lignes();
        appliquer(etat, new Suivi(new Trace(null, null), 0, 0));
    }

    /** Nouvel état après une application, et le suivi de la version écrite. */
    public final void appliquer(Etat nouveau, Suivi suivi) {
        this.etat = nouveau.etat();
        this.aAppliquer = nouveau.aAppliquer();
        this.inchangees = nouveau.inchangees();
        this.appliquees = nouveau.appliquees();
        this.rejetees = nouveau.rejetees();
        this.appliquePar = suivi.application().par();
        this.appliqueLe = suivi.application().le();
        this.applications = suivi.applications();
        this.version = suivi.version();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public Demande demande() {
        return new Demande(numero, type, activer, dateOuverture);
    }

    public Trace depot() {
        return new Trace(deposePar, deposeLe);
    }

    public Etat etat() {
        return new Etat(etat, lignes, aAppliquer, inchangees, appliquees, rejetees);
    }

    public Suivi suivi() {
        return new Suivi(new Trace(appliquePar, appliqueLe), applications, version);
    }
}
