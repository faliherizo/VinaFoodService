package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code tarification.parametres_tarification} (ADR 0009) : une ligne par tenant, écrite par insertion puis par mise
 * à jour conditionnelle sur la version lue (ADR 0040) ; lue seulement par JPA.
 */
@Entity
@Table(schema = "tarification", name = "parametres_tarification")
public class ParametresTarificationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "seuil_variation", nullable = false)
    private int seuilVariation;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Version, auteur et instant de la dernière écriture. */
    public record Suivi(long version, String par, Instant le) {
    }

    protected ParametresTarificationJpa() {
    }

    public ParametresTarificationJpa(UUID locataireId, int seuilVariation, Suivi suivi) {
        this.locataireId = locataireId;
        this.seuilVariation = seuilVariation;
        this.version = suivi.version();
        this.modifiePar = suivi.par();
        this.modifieLe = suivi.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public int seuilVariation() {
        return seuilVariation;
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
