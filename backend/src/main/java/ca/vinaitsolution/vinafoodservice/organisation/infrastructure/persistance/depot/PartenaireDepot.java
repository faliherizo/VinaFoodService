package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.PartenaireJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Toujours filtré par tenant ; la RLS reste le second rideau. */
public interface PartenaireDepot extends Repository<PartenaireJpa, PartenaireJpa.Cle> {

    Optional<PartenaireJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<PartenaireJpa> findByLocataireIdOrderByDescriptionCode(UUID locataireId, Limit limite);
}
