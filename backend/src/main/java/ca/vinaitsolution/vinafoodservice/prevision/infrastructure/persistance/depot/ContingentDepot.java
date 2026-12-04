package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.ContingentJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Contingents du tenant : requêtes dérivées filtrées explicitement par tenant (ADR 0009). */
public interface ContingentDepot extends Repository<ContingentJpa, UUID> {

    Optional<ContingentJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<ContingentJpa> findFirst200ByLocataireIdOrderByNomAscIdAsc(UUID locataireId);

    long countByLocataireId(UUID locataireId);
}
