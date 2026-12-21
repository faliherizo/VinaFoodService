package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Entité JPA de {@code synchronisation.parametres} (ADR 0009), en lecture : une ligne au plus par tenant. L'écriture est
 * conditionnelle sur la version (ADR 0040) ; l'auteur est absent pour une ligne écrite avant le suivi des versions.
 */
@Entity
@Table(schema = "synchronisation", name = "parametres")
public class ParametresSynchronisationJpa {

    @Id
    private UUID locataireId;

    private int dureeHorsLigneHeures;

    private long version;

    private String modifiePar;

    private Instant modifieLe;

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String par, Instant le) {
    }

    protected ParametresSynchronisationJpa() {
    }

    public ParametresSynchronisationJpa(UUID locataireId, int dureeHorsLigneHeures, Revision revision) {
        this.locataireId = locataireId;
        this.dureeHorsLigneHeures = dureeHorsLigneHeures;
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe);
    }

    public int dureeHorsLigneHeures() {
        return dureeHorsLigneHeures;
    }

    public long version() {
        return version;
    }

    public Optional<String> modifiePar() {
        return Optional.ofNullable(modifiePar);
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
