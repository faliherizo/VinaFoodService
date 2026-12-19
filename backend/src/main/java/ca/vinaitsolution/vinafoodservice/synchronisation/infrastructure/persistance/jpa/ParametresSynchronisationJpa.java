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

    protected ParametresSynchronisationJpa() {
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
