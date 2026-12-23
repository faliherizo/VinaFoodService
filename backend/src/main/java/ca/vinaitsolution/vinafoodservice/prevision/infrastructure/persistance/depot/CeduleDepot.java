package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.enregistrement.CeduleEffectifEnregistrement;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.CeduleJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Cédules du tenant : requêtes dérivées filtrées explicitement par tenant, bornées à 1 000 (ADR 0009). */
public interface CeduleDepot extends Repository<CeduleJpa, UUID> {

    List<CeduleJpa> findFirst1000ByLocataireIdAndContingentIdInOrderByPremiereArriveeAscIdAsc(UUID locataireId,
                                                                                              Collection<UUID> contingents);

    List<CeduleJpa> findFirst1000ByLocataireIdAndSiteIdOrderByPremiereArriveeAscIdAsc(UUID locataireId, UUID siteId);

    /** Cédules de ces sites (VF-81). */
    List<CeduleJpa> findFirst1000ByLocataireIdAndSiteIdInOrderByPremiereArriveeAscIdAsc(UUID locataireId, Collection<UUID> sites);

    long countByLocataireId(UUID locataireId);

    /** Cédules des sites commencées au plus tard à cette date, avec l'effectif de leur contingent, en une requête (VF-51). */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.enregistrement.CeduleEffectifEnregistrement(c, k.effectif)
            from CeduleJpa c join ContingentJpa k on k.locataireId = c.locataireId and k.id = c.contingentId
            where c.locataireId = :locataire and c.siteId in :sites and c.premiereArrivee <= :au""")
    List<CeduleEffectifEnregistrement> desSites(@Param("locataire") UUID locataire, @Param("sites") Collection<UUID> sites,
                                                @Param("au") LocalDate au);
}
