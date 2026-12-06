package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.SurplusJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Registre des surplus du tenant : requêtes filtrées explicitement par tenant, paramétrées, paginées (ADR 0009). */
public interface SurplusDepot extends Repository<SurplusJpa, UUID> {

    /** Surplus inscrits au plus tard ce jour et encore utilisables ce jour, par date limite croissante. */
    @Query(value = "SELECT s FROM SurplusJpa s WHERE s.locataireId = :locataire AND s.siteId = :site AND s.jour <= :jour "
            + "AND s.utiliserAuPlusTard >= :jour ORDER BY s.utiliserAuPlusTard ASC, s.id ASC",
            countQuery = "SELECT COUNT(s) FROM SurplusJpa s WHERE s.locataireId = :locataire AND s.siteId = :site AND s.jour <= :jour "
                    + "AND s.utiliserAuPlusTard >= :jour")
    Page<SurplusJpa> utilisables(@Param("locataire") UUID locataire, @Param("site") UUID site, @Param("jour") LocalDate jour,
                                 Pageable page);

    /**
     * Surplus utilisables ce jour de plusieurs sites, en une requête (VF-34b, ADR 0163) : par site, les {@code maximum} premiers par
     * date limite croissante.
     */
    @Query(value = "SELECT * FROM (SELECT s.*, ROW_NUMBER() OVER (PARTITION BY s.site_id ORDER BY s.utiliser_au_plus_tard, s.id) "
            + "AS rang FROM production.surplus s WHERE s.locataire_id = :locataire AND s.site_id IN (:sites) AND s.jour <= :jour "
            + "AND s.utiliser_au_plus_tard >= :jour) classes WHERE rang <= :maximum ORDER BY site_id, rang", nativeQuery = true)
    List<SurplusJpa> utilisablesDesSites(@Param("locataire") UUID locataire, @Param("sites") Collection<UUID> sites,
                                         @Param("jour") LocalDate jour, @Param("maximum") int maximum);
}
