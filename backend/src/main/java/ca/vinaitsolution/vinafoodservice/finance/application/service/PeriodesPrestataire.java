package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrestatairesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AffectationFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Périodes d'un prestataire, par site (ADR 0173, 0195). Lues de ses budgets, elles bornent sa part du journal : un jour qu'aucune ne
 * couvre n'est pas de sa part, même sur un site qu'il dessert, l'attribution passant par les budgets. Lues de ses affectations, elles
 * bornent les semaines dont il a pu saisir le prévisionnel.
 */
public final class PeriodesPrestataire {

    private final Map<UUID, List<PeriodeService>> parSite;

    private PeriodesPrestataire(Map<UUID, List<PeriodeService>> parSite) {
        this.parSite = Map.copyOf(parSite);
    }

    /**
     * Périodes des budgets de ce prestataire dans les exercices qui touchent l'intervalle (une lecture par exercice, deux au plus pour
     * une fenêtre de quelques semaines) ; seuls ses jours comptent, tous ses sites sont gardés.
     */
    public static PeriodesPrestataire lire(BudgetsLecture budgets, LocataireId locataire, UUID prestataire, CriteresFenetre fenetre) {
        return new PeriodesPrestataire(IntStream.rangeClosed(fenetre.du().getYear(), fenetre.au().getYear()).boxed()
                .flatMap(annee -> budgets.budgetsExercice(locataire, new Exercice(annee)).stream())
                .filter(budget -> budget.prestataire().prestataireId().equals(prestataire))
                .collect(Collectors.groupingBy(BudgetExerciceVue::siteId, Collectors.mapping(BudgetExerciceVue::periode, Collectors.toList()))));
    }

    /** Périodes pendant lesquelles ce prestataire a desservi chaque site, dans les exercices qui touchent l'intervalle. */
    public static PeriodesPrestataire desservies(PrestatairesFinance prestataires, LocataireId locataire, UUID prestataire,
                                                 CriteresFenetre fenetre) {
        return new PeriodesPrestataire(IntStream.rangeClosed(fenetre.du().getYear(), fenetre.au().getYear()).boxed()
                .flatMap(annee -> prestataires.affectations(locataire, new Exercice(annee)).stream())
                .filter(affectation -> affectation.prestataireId().equals(prestataire))
                .collect(Collectors.groupingBy(AffectationFinanceVue::siteId, Collectors.mapping(AffectationFinanceVue::periode,
                        Collectors.toList()))));
    }

    /** Ce jour du site est-il de la part du prestataire ? */
    public boolean couvre(UUID site, LocalDate jour) {
        return periodes(site).stream().anyMatch(periode -> periode.contient(jour));
    }

    /** Une de ses périodes du site touche-t-elle cet intervalle ? */
    public boolean touche(UUID site, LocalDate du, LocalDate au) {
        return periodes(site).stream().anyMatch(periode -> periode.inter(du, au).isPresent());
    }

    private List<PeriodeService> periodes(UUID site) {
        return Optional.ofNullable(parSite.get(site)).orElse(List.of());
    }
}
