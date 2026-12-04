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

/** Entité JPA de {@code tarification.contrat} (ADR 0009) : seul le suivi de version change après la création. */
@Entity
@Table(schema = "tarification", name = "contrat")
@IdClass(ContratJpa.Cle.class)
public class ContratJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "fournisseur_id", nullable = false, updatable = false)
    private UUID fournisseurId;

    @Column(nullable = false, updatable = false)
    private String numero;

    @Column(nullable = false, updatable = false)
    private LocalDate debut;

    @Column(nullable = false, updatable = false)
    private LocalDate fin;

    @Column(nullable = false)
    private long version;

    @Column(name = "cree_par", nullable = false, updatable = false)
    private String creePar;

    @Column(name = "cree_le", nullable = false, updatable = false)
    private Instant creeLe;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Fournisseur, numéro et période. */
    public record Conditions(UUID fournisseurId, String numero, LocalDate debut, LocalDate fin) {
    }

    /** Version, auteur et instant d'une écriture. */
    public record Suivi(long version, String par, Instant le) {
    }

    protected ContratJpa() {
    }

    public ContratJpa(Cle cle, Conditions conditions, Suivi creation) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.fournisseurId = conditions.fournisseurId();
        this.numero = conditions.numero();
        this.debut = conditions.debut();
        this.fin = conditions.fin();
        this.creePar = creation.par();
        this.creeLe = creation.le();
        suivre(creation);
    }

    public final void suivre(Suivi suivi) {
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

    public Conditions conditions() {
        return new Conditions(fournisseurId, numero, debut, fin);
    }

    public Suivi suivi() {
        return new Suivi(version, modifiePar, modifieLe);
    }
}
