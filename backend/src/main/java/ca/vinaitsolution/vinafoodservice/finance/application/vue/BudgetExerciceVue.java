package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;

import java.util.Optional;
import java.util.UUID;

/** Budget d'un site pour l'exercice mesuré : prestataire, état et montants de la dernière révision approuvée. */
public record BudgetExerciceVue(UUID budgetId, UUID siteId, PrestataireSiteFinanceVue prestataire, EtatBudget etat,
                                Optional<RepartitionBudget> approuve) {
}
