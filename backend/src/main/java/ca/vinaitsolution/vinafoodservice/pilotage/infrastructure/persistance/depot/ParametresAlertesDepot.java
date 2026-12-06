package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ParametresAlertesJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres des alertes du tenant (une ligne au plus). */
public interface ParametresAlertesDepot extends Repository<ParametresAlertesJpa, UUID> {

    Optional<ParametresAlertesJpa> findByLocataireId(UUID locataireId);
}
