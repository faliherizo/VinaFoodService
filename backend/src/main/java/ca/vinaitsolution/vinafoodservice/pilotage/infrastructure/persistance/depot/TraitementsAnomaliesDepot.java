package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.TraitementAnomalieJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Traitements des anomalies du tenant, en ajout seul ; seul le dernier traitement d'une clé fait son état. */
public interface TraitementsAnomaliesDepot extends Repository<TraitementAnomalieJpa, TraitementAnomalieJpa.Cle> {

    /** Dernier traitement de chaque clé demandée (le plus récent, puis le plus grand identifiant à instant égal). */
    @Query(value = "SELECT DISTINCT ON (cle) * FROM pilotage.traitement_anomalie WHERE locataire_id = :locataire AND cle IN (:cles) "
            + "ORDER BY cle, traite_le DESC, id DESC", nativeQuery = true)
    List<TraitementAnomalieJpa> derniers(@Param("locataire") UUID locataire, @Param("cles") Collection<String> cles);

    /**
     * Clés des anomalies de ces sites dont le dernier traitement les exclut des calculs, sur une donnée de repas (présence ou
     * production) dont le jour (« site|jour|type ») tombe dans la période ; une clé de plus que la borne du port publié, pour que
     * l'adaptateur refuse un dépassement au lieu de tronquer.
     */
    @Query(value = "SELECT d.cle FROM (SELECT DISTINCT ON (cle) cle, decision FROM pilotage.traitement_anomalie "
            + "WHERE locataire_id = :locataire AND site_id IN (:sites) AND split_part(cle, ':', 2) IN ('PRESENCE', 'PRODUCTION') "
            + "AND split_part(split_part(cle, ':', 3), '|', 2) BETWEEN :du AND :au ORDER BY cle, traite_le DESC, id DESC) d "
            + "WHERE d.decision = 'EXCLUE' ORDER BY d.cle LIMIT " + (DonneesExclues.EXCLUSIONS_MAX + 1), nativeQuery = true)
    List<String> exclues(@Param("locataire") UUID locataire, @Param("sites") Collection<UUID> sites, @Param("du") String du,
                         @Param("au") String au);

    TraitementAnomalieJpa save(TraitementAnomalieJpa traitement);
}
