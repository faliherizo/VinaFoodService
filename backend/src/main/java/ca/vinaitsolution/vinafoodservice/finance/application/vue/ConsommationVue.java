package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ConsommationBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Frequence;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consommation des budgets d'un exercice (EF-51 à EF-53) : jour de la mesure et part écoulée, seuils, indicateurs de l'ensemble filtré,
 * consommation de chaque site (avec ses facteurs) et budget, réalisé et engagé de chaque période de la fréquence.
 */
public record ConsommationVue(Mesure mesure, ConsommationBudget.Consommation indicateurs, List<SiteConsommationVue> sites,
                              List<PeriodeConsommationVue> periodes) {

    /** Exercice, fréquence, jour de la mesure, part écoulée, seuils et devise. */
    public record Mesure(Exercice exercice, Frequence frequence, LocalDate aujourdhui, BigDecimal partEcoulee, SeuilsBudget seuils,
                         String devise) {
    }

    /** Site, prestataire, budget (identifiant, état) et consommation. */
    public record SiteConsommationVue(ReferencesBudgetsVue.SiteReferenceVue site, Optional<UUID> budgetId, Optional<EtatBudget> etat,
                                      ConsommationBudget.Consommation consommation) {
    }

    /** Période, budget, réalisé et engagé. */
    public record PeriodeConsommationVue(PeriodeBudget periode, BigDecimal budget, BigDecimal realise, BigDecimal engage) {
    }
}
