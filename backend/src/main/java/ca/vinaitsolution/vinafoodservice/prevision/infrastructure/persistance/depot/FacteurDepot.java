package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.FacteurJpa;
import org.springframework.data.repository.Repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Facteurs du tenant : requêtes dérivées filtrées explicitement par tenant, bornées à 1 000 (ADR 0009). */
public interface FacteurDepot extends Repository<FacteurJpa, UUID> {

    Optional<FacteurJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    /** Facteurs du site qui chevauchent [du, au] : début au plus tard {@code au}, fin au plus tôt {@code du}. */
    List<FacteurJpa> findFirst1000ByLocataireIdAndSiteIdAndDuLessThanEqualAndAuGreaterThanEqualOrderByDuAscIdAsc(UUID locataireId,
                                                                                                             UUID siteId,
                                                                                                             LocalDate au,
                                                                                                             LocalDate du);

    /** Facteurs de ces sites qui chevauchent [du, au] (VF-81). */
    List<FacteurJpa> findFirst1000ByLocataireIdAndSiteIdInAndDuLessThanEqualAndAuGreaterThanEqualOrderByDuAscIdAsc(UUID locataireId,
                                                                                                               Collection<UUID> sites,
                                                                                                               LocalDate au,
                                                                                                               LocalDate du);

    long countByLocataireId(UUID locataireId);

    long deleteByLocataireIdAndId(UUID locataireId, UUID id);
}
