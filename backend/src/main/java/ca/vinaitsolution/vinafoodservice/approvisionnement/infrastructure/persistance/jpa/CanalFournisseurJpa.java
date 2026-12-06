package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code approvisionnement.canal_fournisseur} (ADR 0009), lue seulement : écrite par insertion puis par mise à jour conditionnelle sur la version lue. */
@Entity
@Table(schema = "approvisionnement", name = "canal_fournisseur")
@IdClass(CanalFournisseurJpa.Cle.class)
public class CanalFournisseurJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "fournisseur_id")
    private UUID fournisseurId;

    @Column(name = "courriel")
    private String courriel;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID fournisseurId) implements Serializable {
    }

    protected CanalFournisseurJpa() {
    }

    public String courriel() {
        return courriel;
    }

    public long version() {
        return version;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
