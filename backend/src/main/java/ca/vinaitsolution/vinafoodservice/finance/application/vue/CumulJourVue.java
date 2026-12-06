package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Somme des écritures d'une nature un jour donné, pour les sites demandés. */
public record CumulJourVue(LocalDate jour, NatureEcriture nature, BigDecimal somme) {
}
