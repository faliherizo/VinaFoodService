package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RegleCompositionJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Règles de composition du tenant (au plus 30), filtrées explicitement par tenant (ADR 0009). */
public interface RegleCompositionDepot extends Repository<RegleCompositionJpa, RegleCompositionJpa.Cle> {

    Optional<RegleCompositionJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    List<RegleCompositionJpa> findByLocataireIdOrderByStrategieAscIdAsc(UUID locataireId);

    List<RegleCompositionJpa> findByLocataireIdAndEstActiveTrue(UUID locataireId);

    long countByLocataireId(UUID locataireId);
}
