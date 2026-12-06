package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;

import java.math.BigDecimal;
import java.util.UUID;

/** Somme des écritures d'une nature pour un site, sur une fenêtre de jours. */
public record CumulSiteVue(UUID siteId, NatureEcriture nature, BigDecimal somme) {
}
