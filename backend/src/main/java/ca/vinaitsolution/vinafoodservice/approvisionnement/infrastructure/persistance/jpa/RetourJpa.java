package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/** Entité JPA de {@code approvisionnement.retour} (ADR 0130, 0189), figée à l'attestation : article rendu d'une demande de remboursement. */
@Entity
@Table(schema = "approvisionnement", name = "retour")
@IdClass(RetourJpa.Cle.class)
public class RetourJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID demandeId;

    @Id
    private UUID denreeId;

    private String denreeNom;

    private UUID motifRetourId;

    private BigDecimal quantite;

    private BigDecimal prix;

    private BigDecimal montant;

    /** Clé composée : demande et denrée. */
    public record Cle(UUID locataireId, UUID demandeId, UUID denreeId) implements Serializable {
    }

    /** Motif, quantité rendue, prix unitaire et montant. */
    public record Rendu(UUID motifRetourId, BigDecimal quantite, BigDecimal prix, BigDecimal montant) {
    }

    protected RetourJpa() {
    }

    public RetourJpa(Cle cle, String denreeNom, Rendu rendu) {
        this.locataireId = cle.locataireId();
        this.demandeId = cle.demandeId();
        this.denreeId = cle.denreeId();
        this.denreeNom = denreeNom;
        this.motifRetourId = rendu.motifRetourId();
        this.quantite = rendu.quantite();
        this.prix = rendu.prix();
        this.montant = rendu.montant();
    }

    public UUID denreeId() {
        return denreeId;
    }

    public String denreeNom() {
        return denreeNom;
    }

    public Rendu rendu() {
        return new Rendu(motifRetourId, quantite, prix, montant);
    }
}
