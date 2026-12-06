package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AccuseAlerteJpa;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Accusés des alertes du tenant, en ajout seul ; seul le dernier accusé d'une clé fait son état. */
public interface AccusesAlertesDepot extends Repository<AccuseAlerteJpa, AccuseAlerteJpa.Cle> {

    /** Dernier accusé de chaque clé demandée (le plus récent, puis le plus grand identifiant à instant égal). */
    @Query(value = "SELECT DISTINCT ON (cle) * FROM pilotage.accuse_alerte WHERE locataire_id = :locataire AND cle IN (:cles) "
            + "ORDER BY cle, accuse_le DESC, id DESC", nativeQuery = true)
    List<AccuseAlerteJpa> derniers(@Param("locataire") UUID locataire, @Param("cles") Collection<String> cles);

    AccuseAlerteJpa save(AccuseAlerteJpa accuse);
}
