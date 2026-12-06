package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ParametresTraiteurJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Paramètres du service de traiteur du tenant (une ligne au plus). */
public interface ParametresTraiteurDepot extends Repository<ParametresTraiteurJpa, UUID> {

    Optional<ParametresTraiteurJpa> findByLocataireId(UUID locataireId);
}
