package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.RoleJpa;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes dérivées toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface RoleDepot extends JpaRepository<RoleJpa, UUID> {

    Optional<RoleJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<RoleJpa> findFirst200ByLocataireIdOrderByCode(UUID locataireId);

    List<RoleJpa> findByLocataireIdAndIdIn(UUID locataireId, Collection<UUID> ids);
}
