package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code integration.ligne_lot} : dernier verdict d'une ligne ; seuls son statut et sa clé changent. */
@Entity
@Table(schema = "integration", name = "ligne_lot")
@IdClass(LigneLotJpa.Cle.class)
public class LigneLotJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "lot_id")
    private UUID lotId;

    @Id
    private int numero;

    @Column(nullable = false)
    private String statut;

    @Column(nullable = false)
    private String cle;

    /** Clé composée : tenant, lot et numéro de ligne. */
    public record Cle(UUID locataireId, UUID lotId, int numero) implements Serializable {
    }

    protected LigneLotJpa() {
    }

    public LigneLotJpa(Cle cle, String statut, String cleNaturelle) {
        this.locataireId = cle.locataireId();
        this.lotId = cle.lotId();
        this.numero = cle.numero();
        juger(statut, cleNaturelle);
    }

    /** Nouveau verdict de la ligne. */
    public final void juger(String nouveauStatut, String cleNaturelle) {
        this.statut = nouveauStatut;
        this.cle = cleNaturelle;
    }

    public int numero() {
        return numero;
    }

    public String statut() {
        return statut;
    }

    public String cle() {
        return cle;
    }
}
