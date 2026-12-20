package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Indicateur d'un tableau de bord (EF-60, ADR 0141) : code, unité ({@code MONTANT}, {@code NOMBRE}, {@code PERSONNES},
 * {@code POURCENTAGE}), horizon
 * ({@code PERIODE}, {@code JOUR}, {@code INSTANT}), état ({@code DISPONIBLE} ou {@code INDISPONIBLE} avec son motif), période et
 * période comparée, sites comptés, valeur (nulle si rien n'est mesurable), valeur comparée, montant minimal, facteurs publiés et
 * valeur par site ; devise des montants des facteurs quand elle n'est pas celle des coûts (budget : devise de tenue, VF-52).
 */
public record IndicateurTableauReponse(String code, String unite, String horizon, String etat, String motif, PeriodeReponse periode,
                                       PeriodeReponse periodeComparee, int nombreSites, BigDecimal valeur, BigDecimal valeurComparee,
                                       boolean partiel, List<FacteurIndicateurReponse> facteurs,
                                       List<ValeurSiteIndicateurReponse> parSite, String devise) {
}
