package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.jpa.ParametresSynchronisationJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de la synchronisation du tenant (une ligne au plus). */
public interface ParametresSynchronisationDepot extends Repository<ParametresSynchronisationJpa, UUID> {

    Optional<ParametresSynchronisationJpa> findByLocataireId(UUID locataireId);
}
