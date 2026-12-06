package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.ParametresProductionJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres de production du tenant (une ligne au plus). */
public interface ParametresProductionDepot extends Repository<ParametresProductionJpa, UUID> {

    Optional<ParametresProductionJpa> findByLocataireId(UUID locataireId);
}
