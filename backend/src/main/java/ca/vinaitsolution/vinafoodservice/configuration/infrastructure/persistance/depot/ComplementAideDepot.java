package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.ComplementAideJpa;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/** Spring Data JPA (ADR 0009) : requêtes toujours filtrées par tenant ; la RLS reste le second rideau. */
public interface ComplementAideDepot extends JpaRepository<ComplementAideJpa, ComplementAideJpa.Cle> {

    List<ComplementAideJpa> findByLocataireIdOrderByCleEcranAsc(UUID locataireId, Pageable borne);

    long countByLocataireId(UUID locataireId);
}
