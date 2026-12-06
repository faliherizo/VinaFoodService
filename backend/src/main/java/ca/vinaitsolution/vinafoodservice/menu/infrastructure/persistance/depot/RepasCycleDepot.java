package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RepasCycleJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Repas composés d'un cycle, filtrés explicitement par tenant (ADR 0009). */
public interface RepasCycleDepot extends Repository<RepasCycleJpa, RepasCycleJpa.Cle> {

    /** Au plus 120 jours × les types de repas désignés du tenant. */
    List<RepasCycleJpa> findByLocataireIdAndCycleIdOrderByJourAscTypeRepasIdAsc(UUID locataireId, UUID cycleId);
}
