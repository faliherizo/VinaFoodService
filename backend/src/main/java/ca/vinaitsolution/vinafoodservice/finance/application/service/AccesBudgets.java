package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;

import java.util.UUID;

/** Charge un budget du tenant dont le site est dans la portée de la permission ; sinon il n'existe pas pour l'appelant (404). */
public record AccesBudgets(BudgetRepository budgets, PorteeBudgets portee) {

    /** @throws BudgetIntrouvable si le budget est absent du tenant ou hors portée */
    public Budget exiger(LocataireId locataire, UUID budget, PermissionBudget permission) {
        return budgets.charger(locataire, new BudgetId(budget))
                .filter(trouve -> portee.couvre(permission, trouve.affectation().site()))
                .orElseThrow(BudgetIntrouvable::new);
    }
}
