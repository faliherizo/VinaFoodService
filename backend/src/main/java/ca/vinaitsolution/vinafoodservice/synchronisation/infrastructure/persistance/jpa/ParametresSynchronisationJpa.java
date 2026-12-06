package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code synchronisation.parametres} (ADR 0009), en lecture : une ligne au plus par tenant. */
@Entity
@Table(schema = "synchronisation", name = "parametres")
public class ParametresSynchronisationJpa {

    @Id
    private UUID locataireId;

    private int dureeHorsLigneHeures;

    protected ParametresSynchronisationJpa() {
    }

    public int dureeHorsLigneHeures() {
        return dureeHorsLigneHeures;
    }
}
