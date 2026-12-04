package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.CeduleJpa;
import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Cédules du tenant : requêtes dérivées filtrées explicitement par tenant, bornées à 1 000 (ADR 0009). */
public interface CeduleDepot extends Repository<CeduleJpa, UUID> {

    List<CeduleJpa> findFirst1000ByLocataireIdAndContingentIdInOrderByPremiereArriveeAscIdAsc(UUID locataireId,
                                                                                              Collection<UUID> contingents);

    List<CeduleJpa> findFirst1000ByLocataireIdAndSiteIdOrderByPremiereArriveeAscIdAsc(UUID locataireId, UUID siteId);

    long countByLocataireId(UUID locataireId);
}
