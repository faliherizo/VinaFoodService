package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ReglageAlerteJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Réglages des types d'alerte du tenant (au plus un par type du logiciel). */
public interface ReglagesAlertesDepot extends Repository<ReglageAlerteJpa, ReglageAlerteJpa.Cle> {

    List<ReglageAlerteJpa> findByLocataireId(UUID locataireId);
}
