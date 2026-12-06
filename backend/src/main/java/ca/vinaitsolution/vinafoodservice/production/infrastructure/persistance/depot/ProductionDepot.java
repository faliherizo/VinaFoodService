package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.ProductionJpa;
import org.springframework.data.repository.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Productions du tenant : requêtes dérivées filtrées explicitement par tenant, bornées à 1 000 lignes (ADR 0009, 0050). */
public interface ProductionDepot extends Repository<ProductionJpa, UUID> {

    List<ProductionJpa> findFirst1000ByLocataireIdAndSiteIdAndJourOrderByTypeRepasIdAscNomMetsAscIdAsc(UUID locataireId, UUID siteId,
                                                                                                      LocalDate jour);
}
