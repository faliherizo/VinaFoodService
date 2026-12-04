package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.DenreeJpa;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Denrées du tenant : requêtes dérivées filtrées explicitement par tenant (ADR 0009). */
public interface DenreeDepot extends Repository<DenreeJpa, UUID> {

    Optional<DenreeJpa> findByLocataireIdAndId(UUID locataireId, UUID id);
}
