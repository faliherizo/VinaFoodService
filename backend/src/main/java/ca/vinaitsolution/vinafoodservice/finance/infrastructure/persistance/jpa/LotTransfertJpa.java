package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code finance.lot_transfert} (VF-58, ADR 0009), lue seulement : parts de lots d'une ligne de transfert. */
@Entity
@Table(schema = "finance", name = "lot_transfert")
@IdClass(LotTransfertJpa.Cle.class)
public class LotTransfertJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "transfert_id")
    private UUID transfertId;

    @Id
    @Column(name = "rang")
    private int rang;

    @Id
    @Column(name = "ordre")
    private int ordre;

    @Column(name = "lot_id", nullable = false)
    private UUID lotId;

    @Column(name = "numero")
    private String numero;

    @Column(name = "peremption")
    private LocalDate peremption;

    @Column(name = "congele_le")
    private LocalDate congeleLe;

    @Column(name = "quantite", nullable = false)
    private BigDecimal quantite;

    /** Clé composée : tenant, transfert, rang de la ligne, ordre du lot. */
    public record Cle(UUID locataireId, UUID transfertId, int rang, int ordre) implements Serializable {
    }

    protected LotTransfertJpa() {
    }

    public UUID transfertId() {
        return transfertId;
    }

    public int rang() {
        return rang;
    }

    public UUID lotId() {
        return lotId;
    }

    public String numero() {
        return numero;
    }

    public LocalDate peremption() {
        return peremption;
    }

    public LocalDate congeleLe() {
        return congeleLe;
    }

    public BigDecimal quantite() {
        return quantite;
    }
}
