package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;

/** Seuils d'alerte des budgets et leur version (0 : jamais enregistrés, seuils par défaut). */
public record ParametresBudgetVue(SeuilsBudget seuils, long version) {

    public static final ParametresBudgetVue PAR_DEFAUT = new ParametresBudgetVue(SeuilsBudget.PAR_DEFAUT, 0);
}
