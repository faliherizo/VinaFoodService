package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code approvisionnement.demande_remboursement} (ADR 0130, 0189), figée à l'attestation : une au plus par réception,
 * dont elle porte l'identifiant.
 */
@Entity
@Table(schema = "approvisionnement", name = "demande_remboursement")
@IdClass(DemandeRemboursementJpa.Cle.class)
public class DemandeRemboursementJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID receptionId;

    private String numero;

    private BigDecimal montant;

    private String emisePar;

    private Instant emiseLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Numéro et montant. */
    public record Montant(String numero, BigDecimal montant) {
    }

    /** Auteur et instant de l'émission (ceux de l'attestation). */
    public record Emission(String par, Instant le) {
    }

    protected DemandeRemboursementJpa() {
    }

    public DemandeRemboursementJpa(Cle cle, UUID receptionId, Montant montant, Emission emission) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.receptionId = receptionId;
        this.numero = montant.numero();
        this.montant = montant.montant();
        this.emisePar = emission.par();
        this.emiseLe = emission.le();
    }

    public UUID id() {
        return id;
    }

    public Montant montant() {
        return new Montant(numero, montant);
    }

    public Instant emiseLe() {
        return emiseLe;
    }
}
