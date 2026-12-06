package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ModificationMenuJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.UUID;

/** Historique des remplacements de repas d'un cycle, filtré explicitement par tenant (ADR 0009). */
public interface ModificationMenuDepot extends Repository<ModificationMenuJpa, ModificationMenuJpa.Cle> {

    Page<ModificationMenuJpa> findByLocataireIdAndCycleIdOrderByLeDescIdAsc(UUID locataireId, UUID cycleId, Pageable page);
}
