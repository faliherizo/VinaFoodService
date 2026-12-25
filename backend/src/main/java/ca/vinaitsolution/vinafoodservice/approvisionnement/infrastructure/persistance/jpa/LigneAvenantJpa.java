package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/** Entité JPA de {@code approvisionnement.ligne_avenant} (VF-92) : quantité commandée avant et après un avenant, en ajout seul. */
@Entity
@Table(schema = "approvisionnement", name = "ligne_avenant")
@IdClass(LigneAvenantJpa.Cle.class)
public class LigneAvenantJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "avenant_id")
    private UUID avenantId;

    @Id
    @Column(name = "denree_id")
    private UUID denreeId;

    @Column(name = "avant", nullable = false)
    private BigDecimal avant;

    @Column(name = "apres", nullable = false)
    private BigDecimal apres;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID avenantId, UUID denreeId) implements Serializable {
    }

    protected LigneAvenantJpa() {
    }

    public LigneAvenantJpa(Cle cle, BigDecimal avant, BigDecimal apres) {
        this.locataireId = cle.locataireId();
        this.avenantId = cle.avenantId();
        this.denreeId = cle.denreeId();
        this.avant = avant;
        this.apres = apres;
    }

    public UUID avenantId() {
        return avenantId;
    }

    public UUID denreeId() {
        return denreeId;
    }

    public BigDecimal avant() {
        return avant;
    }

    public BigDecimal apres() {
        return apres;
    }
}
