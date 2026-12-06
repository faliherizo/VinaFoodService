package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;

import java.math.BigDecimal;
import java.util.UUID;

/** Dernier prévisionnel saisi pour un site et une semaine. */
public record PrevisionnelSaisiVue(UUID siteId, SemaineIso semaine, BigDecimal montant) {
}
