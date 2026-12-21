package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusPublieVue;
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
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.production.application.vue.SurplusPublieVue(r.id, r.siteId, r.nomMets, r.portions, r.jour,
              r.utiliserAuPlusTard)
            from (select s.id as id, s.siteId as siteId, s.nomMets as nomMets, s.portions as portions, s.jour as jour,
                    s.utiliserAuPlusTard as utiliserAuPlusTard,
                    row_number() over (partition by s.siteId order by s.utiliserAuPlusTard, s.id) as rang
                  from SurplusJpa s where s.locataireId = :locataire and s.siteId in :sites and s.jour <= :jour
                    and s.utiliserAuPlusTard >= :jour) r
            where r.rang <= :maximum order by r.siteId, r.rang""")
    List<SurplusPublieVue> utilisablesDesSites(@Param("locataire") UUID locataire, @Param("sites") Collection<UUID> sites,
                                               @Param("jour") LocalDate jour, @Param("maximum") int maximum);
}
