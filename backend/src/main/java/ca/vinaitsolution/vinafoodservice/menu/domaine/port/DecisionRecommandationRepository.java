package ca.vinaitsolution.vinafoodservice.menu.domaine.port;

import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;

/** Décisions sur les recommandations, en ajout seul (ADR 0143). */
public interface DecisionRecommandationRepository {

    /** @throws ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PropositionPerimee si la proposition est déjà décidée */
    void ajouter(DecisionRecommandation decision);
}
