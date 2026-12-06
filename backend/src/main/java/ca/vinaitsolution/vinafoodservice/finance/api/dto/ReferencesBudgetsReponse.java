package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Repères de l'écran des budgets : calendrier, portée, sites, prestataires, fréquences, seuils, dernière écriture (nulle si aucune). */
public record ReferencesBudgetsReponse(int exerciceCourant, LocalDate aujourdhui, String semaineCourante, boolean porteeLimitee,
                                       List<SiteBudgetReponse> sites, List<PrestataireBudgetReponse> prestataires, List<String> frequences,
                                       ParametresBudgetReponse parametres, LocalDate derniereEcriture) {
}
