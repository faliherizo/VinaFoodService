package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.enregistrement.PresencesJourEnregistrement;
import ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa.PresenceReelleJpa;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Modifying;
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

    /** Présences sommées par site et par jour, bornes incluses (VF-51) : un agrégat de la base, aucune ligne chargée. */
    @Query("""
            select new ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.enregistrement.PresencesJourEnregistrement(
              p.siteId, p.jour, sum(p.nombre))
            from PresenceReelleJpa p where p.locataireId = :locataire and p.siteId in :#{#fenetre.sites}
              and p.jour between :#{#fenetre.du} and :#{#fenetre.au}
            group by p.siteId, p.jour""")
    List<PresencesJourEnregistrement> sommesParJour(@Param("locataire") UUID locataire, @Param("fenetre") FenetreSites fenetre);

    /**
     * Saisie d'une présence réelle (VF-16, CA-1) : la première saisie d'un repas insère, toute autre le corrige, y compris deux
     * premières saisies simultanées (resynchronisation de la tablette, ADR 0102) — jamais de violation d'unicité.
     */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            insert into PresenceReelleJpa (locataireId, id, siteId, jour, typeRepasId, nombre, saisiePar, saisieLe)
            values (:#{#ligne.cle().locataireId()}, :#{#ligne.cle().id()}, :#{#ligne.cle().siteId()}, :#{#ligne.cle().jour()},
              :#{#ligne.cle().typeRepasId()}, :#{#ligne.saisie().nombre()}, :#{#ligne.saisie().par()}, :#{#ligne.saisie().le()})
            on conflict (locataireId, siteId, jour, typeRepasId) do update set nombre = excluded.nombre,
              saisiePar = excluded.saisiePar, saisieLe = excluded.saisieLe""")
    void enregistrer(@Param("ligne") PresenceReelleJpa ligne);

    /** Sites et période lus, bornes incluses. */
    record FenetreSites(Collection<UUID> sites, LocalDate du, LocalDate au) {
    }
}
