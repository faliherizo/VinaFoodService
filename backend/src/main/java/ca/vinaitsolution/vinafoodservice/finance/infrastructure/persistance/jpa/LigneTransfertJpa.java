package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/** Entité JPA de {@code finance.ligne_transfert} (ADR 0009), lue seulement. */
@Entity
@Table(schema = "finance", name = "ligne_transfert")
@IdClass(LigneTransfertJpa.Cle.class)
public class LigneTransfertJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "transfert_id")
    private UUID transfertId;

    @Id
    @Column(name = "rang")
    private int rang;

    @Column(name = "objet_id", nullable = false)
    private UUID objetId;

    @Column(name = "objet_nom", nullable = false)
    private String objetNom;

    @Column(name = "unite_id")
    private UUID uniteId;

    @Column(name = "quantite", nullable = false)
    private BigDecimal quantite;

    @Column(name = "cout_unitaire", nullable = false)
    private BigDecimal coutUnitaire;

    @Column(name = "valeur", nullable = false)
    private BigDecimal valeur;

    @Column(name = "quantite_recue")
    private BigDecimal quantiteRecue;

    /** Clé composée : tenant, transfert, rang. */
    public record Cle(UUID locataireId, UUID transfertId, int rang) implements Serializable {
    }

    protected LigneTransfertJpa() {
    }

    public UUID transfertId() {
        return transfertId;
    }

    public int rang() {
        return rang;
    }

    public UUID objetId() {
        return objetId;
    }

    public String objetNom() {
        return objetNom;
    }

    public UUID uniteId() {
        return uniteId;
    }

    public BigDecimal quantite() {
        return quantite;
    }

    public BigDecimal coutUnitaire() {
        return coutUnitaire;
    }

    public BigDecimal valeur() {
        return valeur;
    }

    public BigDecimal quantiteRecue() {
        return quantiteRecue;
    }
}
