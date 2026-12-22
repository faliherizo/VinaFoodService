package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;

import java.util.UUID;

/**
 * Charge un budget du tenant dont le site est dans la portée de la permission et qui est de la part de la personne (le sien, pour un
 * prestataire, ADR 0195) ; sinon il n'existe pas pour l'appelant (404).
 */
public record AccesBudgets(BudgetRepository budgets, PorteeBudgets portee) {

    /** @throws BudgetIntrouvable si le budget est absent du tenant, hors portée ou d'un autre prestataire que celui de la personne */
    public Budget exiger(LocataireId locataire, UUID budget, PermissionBudget permission) {
        return budgets.charger(locataire, new BudgetId(budget))
                .filter(trouve -> portee.couvre(permission, trouve.affectation().site())
                        && portee.voit(trouve.affectation().prestataire().id().valeur()))
                .orElseThrow(BudgetIntrouvable::new);
    }
}
