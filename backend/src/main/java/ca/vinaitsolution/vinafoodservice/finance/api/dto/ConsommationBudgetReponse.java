package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Consommation des budgets de la portée pour un exercice (EF-51, EF-52) : mesure, indicateurs d'ensemble, sites, périodes. */
public record ConsommationBudgetReponse(int exercice, LocalDate du, LocalDate au, LocalDate aujourdhui, BigDecimal partEcoulee,
                                        String devise, String frequence, SeuilsBudgetReponse seuils, IndicateursBudgetReponse indicateurs,
                                        List<SiteConsommationReponse> sites, List<PeriodeConsommationReponse> periodes) {
}
