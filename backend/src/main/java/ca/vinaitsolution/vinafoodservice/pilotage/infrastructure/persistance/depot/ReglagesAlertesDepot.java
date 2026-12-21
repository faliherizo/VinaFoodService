package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ReglageAlerteJpa;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Réglages des types d'alerte du tenant (au plus un par type du logiciel). */
public interface ReglagesAlertesDepot extends Repository<ReglageAlerteJpa, ReglageAlerteJpa.Cle> {

    List<ReglageAlerteJpa> findByLocataireId(UUID locataireId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ReglageAlerteJpa l where l.locataireId = :locataire")
    void effacer(@Param("locataire") UUID locataire);
}
