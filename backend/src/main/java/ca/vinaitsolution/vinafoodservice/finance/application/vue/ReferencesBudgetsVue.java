package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Références de l'écran des budgets (VF-22) : exercice, jour et semaine courants, portée limitée ou non, sites de la portée et leur
 * prestataire au jour, prestataires, fréquences de consolidation, seuils et date de la dernière écriture.
 */
public record ReferencesBudgetsVue(Calendrier calendrier, boolean porteeLimitee, List<SiteReferenceVue> sites,
                                   List<PrestataireSiteFinanceVue> prestataires, List<String> frequences, Etat etat) {

    /** Exercice, jour et semaine ISO courants. */
    public record Calendrier(int exerciceCourant, LocalDate aujourdhui, String semaineCourante) {
    }

    /** Site, son code, son nom et son prestataire au jour. */
    public record SiteReferenceVue(UUID id, String code, String nom, Optional<PrestataireSiteFinanceVue> prestataire) {
    }

    /** Seuils, dernière écriture du journal et fraîcheur des données comptables (VF-27). */
    public record Etat(ParametresBudgetVue parametres, Optional<LocalDate> derniereEcriture, FraicheurComptableFinanceVue comptables) {
    }
}
