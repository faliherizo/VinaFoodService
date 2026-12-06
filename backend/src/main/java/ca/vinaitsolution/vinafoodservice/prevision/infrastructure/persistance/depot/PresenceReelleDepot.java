package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.PresenceReelleJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Présences réelles du tenant : requêtes dérivées filtrées explicitement par tenant, bornées à 25 000 lignes, au-delà de 121 jours × 200 types de repas (ADR 0009, 0050). */
public interface PresenceReelleDepot extends Repository<PresenceReelleJpa, UUID> {

    Optional<PresenceReelleJpa> findByLocataireIdAndSiteIdAndJourAndTypeRepasId(UUID locataireId, UUID siteId, LocalDate jour,
                                                                                UUID typeRepasId);

    List<PresenceReelleJpa> findFirst25000ByLocataireIdAndSiteIdAndJourBetweenOrderByJourAsc(UUID locataireId, UUID siteId,
                                                                                            LocalDate du, LocalDate au);

    /** Présences réelles de plusieurs sites sur une période, par site puis par jour, sous la limite donnée (VF-34b, ADR 0163). */
    @Query("SELECT p FROM PresenceReelleJpa p WHERE p.locataireId = :locataire AND p.siteId IN :#{#fenetre.sites} "
            + "AND p.jour BETWEEN :#{#fenetre.du} AND :#{#fenetre.au} ORDER BY p.siteId, p.jour, p.typeRepasId")
    List<PresenceReelleJpa> desSites(@Param("locataire") UUID locataire, @Param("fenetre") FenetreSites fenetre, Limit limite);

    /** Sites et période lus, bornes incluses. */
    record FenetreSites(Collection<UUID> sites, LocalDate du, LocalDate au) {
    }
}
