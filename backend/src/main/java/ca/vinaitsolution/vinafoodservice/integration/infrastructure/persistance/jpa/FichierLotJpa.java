package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code integration.fichier_lot} : les octets déposés d'un lot, en ajout seul, lus seulement pour l'appliquer. */
@Entity
@Table(schema = "integration", name = "fichier_lot")
@IdClass(FichierLotJpa.Cle.class)
public class FichierLotJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "lot_id")
    private UUID lotId;

    @Column(nullable = false, updatable = false)
    private byte[] contenu;

    /** Clé composée : tenant et lot. */
    public record Cle(UUID locataireId, UUID lotId) implements Serializable {
    }

    protected FichierLotJpa() {
    }

    public FichierLotJpa(Cle cle, byte[] contenu) {
        this.locataireId = cle.locataireId();
        this.lotId = cle.lotId();
        this.contenu = contenu.clone();
    }

    public byte[] contenu() {
        return contenu.clone();
    }
}
