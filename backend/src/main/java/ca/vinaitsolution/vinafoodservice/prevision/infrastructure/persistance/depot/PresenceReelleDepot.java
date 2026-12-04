package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.PresenceReelleJpa;
import org.springframework.data.repository.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Présences réelles du tenant : requêtes dérivées filtrées explicitement par tenant, bornées à 25 000 lignes, au-delà de 121 jours × 200 types de repas (ADR 0009, 0050). */
public interface PresenceReelleDepot extends Repository<PresenceReelleJpa, UUID> {

    Optional<PresenceReelleJpa> findByLocataireIdAndSiteIdAndJourAndTypeRepasId(UUID locataireId, UUID siteId, LocalDate jour,
                                                                                UUID typeRepasId);

    List<PresenceReelleJpa> findFirst25000ByLocataireIdAndSiteIdAndJourBetweenOrderByJourAsc(UUID locataireId, UUID siteId,
                                                                                            LocalDate du, LocalDate au);
}
