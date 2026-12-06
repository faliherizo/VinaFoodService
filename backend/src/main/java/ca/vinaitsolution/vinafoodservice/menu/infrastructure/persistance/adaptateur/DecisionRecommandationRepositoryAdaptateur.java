package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PropositionPerimee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.DecisionRecommandationRepository;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.DecisionRecommandationDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.RecommandationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Décisions sur les recommandations, en ajout seul (ADR 0143), RLS forcée : une proposition déjà décidée pour le cycle (clé unique,
 * décision concurrente comprise) est périmée.
 */
@Repository
public class DecisionRecommandationRepositoryAdaptateur implements DecisionRecommandationRepository {

    private final EntityManager entites;
    private final DecisionRecommandationDepot depot;
    private final PorteeLocataire portee;

    public DecisionRecommandationRepositoryAdaptateur(EntityManager entites, DecisionRecommandationDepot depot, PorteeLocataire portee) {
        this.entites = entites;
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(DecisionRecommandation decision) {
        portee.appliquer(decision.locataire());
        if (depot.cles(decision.locataire().valeur(), decision.cycle().valeur()).contains(decision.proposition().cle())) {
            throw new PropositionPerimee();
        }
        try {
            entites.persist(RecommandationPersistanceMappeur.enregistrement(decision));
            entites.flush();
        } catch (PersistenceException doublon) {
            throw new PropositionPerimee();
        }
    }
}
