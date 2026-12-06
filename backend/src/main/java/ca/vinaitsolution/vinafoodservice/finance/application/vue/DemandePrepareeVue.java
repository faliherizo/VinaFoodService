package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;

import java.math.BigDecimal;
import java.util.UUID;

/** Demande préparée en brouillon : identifiant, numéro, nature et montant. */
public record DemandePrepareeVue(UUID id, String numero, NatureAjustement nature, BigDecimal montant) {
}
