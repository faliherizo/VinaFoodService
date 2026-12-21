package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code production.parametres} (ADR 0009), en lecture : l'écriture est conditionnelle sur la version (ADR 0040). */
@Entity
@Table(schema = "production", name = "parametres")
public class ParametresProductionJpa {

    @Id
    private UUID locataireId;

    private int seuilEcart;

    private int dureeConservation;

    private long version;

    private String modifiePar;

    private Instant modifieLe;

    protected ParametresProductionJpa() {
    }

    public ParametresProductionJpa(UUID locataireId, Reglage reglage, Revision revision) {
        this.locataireId = locataireId;
        this.seuilEcart = reglage.seuilEcart();
        this.dureeConservation = reglage.dureeConservation();
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    /** Seuil d'écart et durée de conservation. */
    public record Reglage(int seuilEcart, int dureeConservation) {
    }

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String par, Instant le) {
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Reglage reglage() {
        return new Reglage(seuilEcart, dureeConservation);
    }

    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe);
    }
}
