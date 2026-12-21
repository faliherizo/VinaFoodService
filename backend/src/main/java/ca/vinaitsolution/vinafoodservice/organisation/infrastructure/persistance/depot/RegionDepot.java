package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa.RegionJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Toujours filtré par tenant ; la RLS reste le second rideau. */
public interface RegionDepot extends Repository<RegionJpa, RegionJpa.Cle> {

    boolean existsByLocataireIdAndId(UUID locataireId, UUID id);

    List<RegionJpa> findByLocataireIdOrderByDescriptionCode(UUID locataireId, Limit limite);
}
