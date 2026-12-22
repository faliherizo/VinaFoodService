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

    private String saisiPar;

    private Instant saisiLe;

    /** Clé composée : réception, denrée et rang de la saisie. */
    public record Cle(UUID locataireId, UUID receptionId, UUID denreeId, int rang) implements Serializable {
    }

    /** Quantités livrée et retournée, motif du retour (nul sans retour). */
    public record Quantites(BigDecimal livree, BigDecimal retournee, UUID motifRetourId) {
    }

    /** Article livré à la place (nul sans substitution), son prix et son acceptation. */
    public record Substitution(String description, BigDecimal prix, Boolean acceptee) {
    }

    /** Péremption et numéro de lot du fournisseur (facultatifs), auteur et instant de la saisie. */
    public record Saisie(LocalDate peremptionLe, String numeroLot, String par, Instant le) {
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
        return new Substitution(substitution, prixSubstitution, substitutionAcceptee);
    }

    public Saisie saisie() {
        return new Saisie(peremptionLe, numeroLot, saisiPar, saisiLe);
    }
}
