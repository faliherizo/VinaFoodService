package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;

import java.util.UUID;

/** Période pendant laquelle un prestataire a desservi un site, ramenée dans l'intervalle lu (VF-45 ; ADR 0173). */
public record AffectationFinanceVue(UUID siteId, UUID prestataireId, String nom, PeriodeService periode) {
}
