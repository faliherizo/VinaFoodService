package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ParametresAnomaliesJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de la détection d'anomalies du tenant (une ligne au plus). */
public interface ParametresAnomaliesDepot extends Repository<ParametresAnomaliesJpa, UUID> {

    Optional<ParametresAnomaliesJpa> findByLocataireId(UUID locataireId);
}
