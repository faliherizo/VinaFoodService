package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.MontantsServis;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;

import java.util.Optional;
import java.util.UUID;

/**
 * Budget d'un site pour l'exercice mesuré : prestataire, état, montants de la dernière révision approuvée et période de service
 * (ADR 0173 : un site peut en avoir plusieurs, de périodes disjointes).
 */
public record BudgetExerciceVue(UUID budgetId, UUID siteId, PrestataireSiteFinanceVue prestataire, EtatBudget etat,
                                Optional<RepartitionBudget> approuve, PeriodeService periode) {

    /** Montants approuvés mesurés sur la période ; vide tant qu'aucune révision n'est approuvée. */
    public Optional<MontantsServis> servis() {
        return approuve.map(montants -> new MontantsServis(montants, periode));
    }
}
