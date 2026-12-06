package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ReglageAnomalieJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Réglages des types d'anomalie du tenant (au plus un par type du logiciel). */
public interface ReglagesAnomaliesDepot extends Repository<ReglageAnomalieJpa, ReglageAnomalieJpa.Cle> {

    List<ReglageAnomalieJpa> findByLocataireId(UUID locataireId);
}
