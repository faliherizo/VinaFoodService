package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ParametresCourrielsAvisJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Plafond quotidien des courriels d'avis du tenant (VF-59). */
public interface ParametresCourrielsAvisDepot extends Repository<ParametresCourrielsAvisJpa, UUID> {

    Optional<ParametresCourrielsAvisJpa> findById(UUID locataireId);
}
