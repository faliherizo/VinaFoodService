package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Somme des écritures d'une nature pour un site et un jour : la date attribue l'écriture au budget qui la couvre (ADR 0173). */
public record CumulSiteJourVue(UUID siteId, LocalDate jour, NatureEcriture nature, BigDecimal somme) {
}
