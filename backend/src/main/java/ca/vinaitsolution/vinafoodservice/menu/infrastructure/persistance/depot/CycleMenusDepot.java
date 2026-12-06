package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.CycleMenusJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Cycles de menus du tenant : requêtes dérivées filtrées explicitement par tenant (ADR 0009). */
public interface CycleMenusDepot extends Repository<CycleMenusJpa, UUID> {

    Optional<CycleMenusJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    Page<CycleMenusJpa> findByLocataireIdOrderByDebutDescIdAsc(UUID locataireId, Pageable page);

    /** Cycles d'un site dans un état, commencés au plus tard ce jour, du plus récent au plus ancien début (au plus 20 : VF-09). */
    List<CycleMenusJpa> findTop20ByLocataireIdAndSiteIdAndEtatAndDebutLessThanEqualOrderByDebutDescIdAsc(UUID locataireId, UUID siteId,
                                                                                                        String etat, LocalDate debut);

    Page<CycleMenusJpa> findByLocataireIdAndSiteIdInOrderByDebutDescIdAsc(UUID locataireId, Collection<UUID> sites, Pageable page);
}
