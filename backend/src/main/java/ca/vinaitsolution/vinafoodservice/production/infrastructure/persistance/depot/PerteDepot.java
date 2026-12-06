package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa.PerteJpa;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Registre des pertes du tenant : requêtes filtrées explicitement par tenant, paramétrées, paginées (ADR 0009). */
public interface PerteDepot extends Repository<PerteJpa, UUID> {

    Optional<PerteJpa> findByLocataireIdAndId(UUID locataireId, UUID id);

    boolean existsByLocataireIdAndCorrigeId(UUID locataireId, UUID corrigeId);

    /** Écritures en vigueur : celles qu'aucune correction ne remplace, récentes d'abord. */
    @Query(value = "SELECT p FROM PerteJpa p WHERE p.locataireId = :locataire AND p.siteId = :#{#fenetre.site} AND p.jour BETWEEN :#{#fenetre.du} AND :#{#fenetre.au} "
            + "AND NOT EXISTS (SELECT c.id FROM PerteJpa c WHERE c.locataireId = p.locataireId AND c.corrigeId = p.id) "
            + "ORDER BY p.saisieLe DESC, p.id DESC",
            countQuery = "SELECT COUNT(p) FROM PerteJpa p WHERE p.locataireId = :locataire AND p.siteId = :#{#fenetre.site} "
                    + "AND p.jour BETWEEN :#{#fenetre.du} AND :#{#fenetre.au} "
                    + "AND NOT EXISTS (SELECT c.id FROM PerteJpa c WHERE c.locataireId = p.locataireId AND c.corrigeId = p.id)")
    Page<PerteJpa> enVigueur(@Param("locataire") UUID locataire, @Param("fenetre") Fenetre fenetre, Pageable page);

    /** Site et période lus, bornes incluses. */
    record Fenetre(UUID site, LocalDate du, LocalDate au) {
    }
}
