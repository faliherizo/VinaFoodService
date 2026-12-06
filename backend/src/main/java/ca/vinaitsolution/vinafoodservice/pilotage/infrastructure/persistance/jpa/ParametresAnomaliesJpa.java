package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.parametres_anomalies} (ADR 0009), en lecture : l'écriture est conditionnelle sur la version. */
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
