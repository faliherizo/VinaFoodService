package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.parametres_anomalies} (ADR 0009) : une ligne par tenant, écrite sur la version lue. */
@Entity
@Table(schema = "pilotage", name = "parametres_anomalies")
public class ParametresAnomaliesJpa {

    @Id
    private UUID locataireId;

    private long version;

    private String modifiePar;

    private Instant modifieLe;

    protected ParametresAnomaliesJpa() {
    }

    public ParametresAnomaliesJpa(UUID locataireId, long version, String modifiePar, Instant modifieLe) {
        this.locataireId = locataireId;
        this.version = version;
        this.modifiePar = modifiePar;
        this.modifieLe = modifieLe;
    }

    public UUID locataireId() {
        return locataireId;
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
