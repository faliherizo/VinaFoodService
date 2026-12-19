package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;

/**
 * Imputation d'un fait dans une transaction propre (ADR 0160) : elle est validée ou annulée seule, indépendamment de celle de
 * l'appelant ; son échec remonte à l'appelant, qui le consigne (VF-41, ADR 0169).
 */
public interface ImputationIsolee {

    void imputer(ImputerFaitBudgetaireCommande commande);
}
