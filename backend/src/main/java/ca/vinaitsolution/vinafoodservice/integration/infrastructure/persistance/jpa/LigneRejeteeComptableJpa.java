package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code integration.ligne_rejetee_comptable} (VF-27), en ajout seul : rang, référence et motif. */
@Entity
@Table(schema = "integration", name = "ligne_rejetee_comptable")
@IdClass(LigneRejeteeComptableJpa.Cle.class)
public class LigneRejeteeComptableJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "chargement_id")
    private UUID chargementId;

    @Id
    private int rang;

    @Column(updatable = false)
    private String reference;

    @Column(nullable = false, updatable = false)
    private String motif;

    /** Clé composée : tenant, chargement et rang. */
    public record Cle(UUID locataireId, UUID chargementId, int rang) implements Serializable {
    }

    protected LigneRejeteeComptableJpa() {
    }

    public LigneRejeteeComptableJpa(Cle cle, String reference, String motif) {
        this.locataireId = cle.locataireId();
        this.chargementId = cle.chargementId();
        this.rang = cle.rang();
        this.reference = reference;
        this.motif = motif;
    }

    public int rang() {
        return rang;
    }

    public String reference() {
        return reference;
    }

    public String motif() {
        return motif;
    }
}
