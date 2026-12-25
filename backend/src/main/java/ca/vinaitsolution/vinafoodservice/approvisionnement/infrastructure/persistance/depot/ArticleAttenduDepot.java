package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot;

import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa.ArticleAttenduJpa;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.UUID;

/** Quantités qu'attendent les réceptions suivantes du tenant (VF-91), en ajout seul ; chaque requête porte le tenant. */
public interface ArticleAttenduDepot extends Repository<ArticleAttenduJpa, ArticleAttenduJpa.Cle> {

    /** Articles qu'attend une réception suivante ; vide pour une première réception (elle attend les lignes commandées). */
    List<ArticleAttenduJpa> findByLocataireIdAndReceptionId(UUID locataireId, UUID receptionId);
}
