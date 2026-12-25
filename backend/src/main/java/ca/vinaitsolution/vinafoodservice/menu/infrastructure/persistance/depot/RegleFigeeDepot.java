package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.RegleFigeeJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Règles figées des cycles approuvés (VF-90), filtrées explicitement par tenant (ADR 0009). */
public interface RegleFigeeDepot extends Repository<RegleFigeeJpa, RegleFigeeJpa.Cle> {

    /** Au plus 30 : les règles actives du tenant à l'approbation. */
    List<RegleFigeeJpa> findByLocataireIdAndCycleIdOrderByRegleIdAsc(UUID locataireId, UUID cycleId);
}
