package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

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

    TraitementAnomalieJpa save(TraitementAnomalieJpa traitement);
}
