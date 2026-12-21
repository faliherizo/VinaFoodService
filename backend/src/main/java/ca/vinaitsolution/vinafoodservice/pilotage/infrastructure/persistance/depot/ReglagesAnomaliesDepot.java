package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ReglageAnomalieJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Réglages des types d'anomalie du tenant (au plus un par type du logiciel). */
public interface ReglagesAnomaliesDepot extends Repository<ReglageAnomalieJpa, ReglageAnomalieJpa.Cle> {

    List<ReglageAnomalieJpa> findByLocataireId(UUID locataireId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ReglageAnomalieJpa l where l.locataireId = :locataire")
    void effacer(@Param("locataire") UUID locataire);
}
