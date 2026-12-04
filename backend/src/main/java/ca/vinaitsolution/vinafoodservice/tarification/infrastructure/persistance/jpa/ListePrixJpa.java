package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa;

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
 * Entité JPA de {@code tarification.liste_prix} (ADR 0009). Seuls l'état, le compte des lignes en quarantaine et le suivi de version
 * changent après le chargement (droits SQL par colonne).
 */
@Entity
@Table(schema = "tarification", name = "liste_prix")
@IdClass(ListePrixJpa.Cle.class)
public class ListePrixJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "fournisseur_id", nullable = false, updatable = false)
    private UUID fournisseurId;

    @Column(name = "en_vigueur_le", nullable = false, updatable = false)
    private LocalDate enVigueurLe;

    @Column(nullable = false, updatable = false)
    private String source;

    @Column(nullable = false)
    private String etat;

    @Column(name = "nombre_lignes", nullable = false, updatable = false)
    private int nombreLignes;

    @Column(name = "en_quarantaine", nullable = false)
    private int enQuarantaine;

    @Column(name = "en_erreur", nullable = false, updatable = false)
    private int enErreur;

    @Column(name = "charge_par", nullable = false, updatable = false)
    private String chargePar;

    @Column(name = "charge_le", nullable = false, updatable = false)
    private Instant chargeLe;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Fournisseur, date d'entrée en vigueur, source, auteur et instant du chargement. */
    public record Provenance(UUID fournisseurId, LocalDate enVigueurLe, String source, Suivi chargement) {
    }

    /** État et compteurs, déduits des lignes par le domaine. */
    public record Etat(String etat, int nombreLignes, int enQuarantaine, int enErreur) {
    }

    /** Version, auteur et instant de la dernière écriture. */
    public record Suivi(long version, String par, Instant le) {
    }

    protected ListePrixJpa() {
    }

    public ListePrixJpa(Cle cle, Provenance provenance, Etat etat, Suivi suivi) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.fournisseurId = provenance.fournisseurId();
        this.enVigueurLe = provenance.enVigueurLe();
        this.source = provenance.source();
        this.chargePar = provenance.chargement().par();
        this.chargeLe = provenance.chargement().le();
        this.nombreLignes = etat.nombreLignes();
        this.enErreur = etat.enErreur();
        examiner(etat, suivi);
    }

    /** Nouvel état après un examen, et le suivi de la version écrite. */
    public final void examiner(Etat nouveau, Suivi suivi) {
        this.etat = nouveau.etat();
        this.enQuarantaine = nouveau.enQuarantaine();
        this.version = suivi.version();
        this.modifiePar = suivi.par();
        this.modifieLe = suivi.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public Provenance provenance() {
        return new Provenance(fournisseurId, enVigueurLe, source, new Suivi(0, chargePar, chargeLe));
    }

    public Etat etat() {
        return new Etat(etat, nombreLignes, enQuarantaine, enErreur);
    }

    public Suivi suivi() {
        return new Suivi(version, modifiePar, modifieLe);
    }
}
