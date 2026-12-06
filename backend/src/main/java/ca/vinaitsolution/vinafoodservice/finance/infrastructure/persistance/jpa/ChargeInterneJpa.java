package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code finance.charge_interne} (ADR 0009), en ajout seul, lue seulement. */
@Entity
@Table(schema = "finance", name = "charge_interne")
@IdClass(ChargeInterneJpa.Cle.class)
public class ChargeInterneJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "transfert_id", nullable = false)
    private UUID transfertId;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "site_origine_id", nullable = false)
    private UUID siteOrigineId;

    @Column(name = "type_charge_id", nullable = false)
    private UUID typeChargeId;

    @Column(name = "montant", nullable = false)
    private BigDecimal montant;

    @Column(name = "inscrite_par", nullable = false)
    private String inscritePar;

    @Column(name = "inscrite_le", nullable = false)
    private Instant inscriteLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected ChargeInterneJpa() {
    }

    public UUID id() {
        return id;
    }

    public UUID transfertId() {
        return transfertId;
    }

    public UUID typeChargeId() {
        return typeChargeId;
    }

    public BigDecimal montant() {
        return montant;
    }

    public Instant inscriteLe() {
        return inscriteLe;
    }
}
