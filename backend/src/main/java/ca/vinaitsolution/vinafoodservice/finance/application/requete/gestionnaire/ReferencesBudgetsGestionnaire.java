package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ContexteBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.LecturesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ReferencesBudgetsRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresBudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesBudgetsVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Frequence;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Références de l'écran des budgets (VF-22) : sites de la portée de {@code finance.budget.lire} et leur prestataire au jour, prestataires
 * de ces sites, fréquences de consolidation, seuils du tenant, date de la dernière écriture et fraîcheur des données comptables (VF-27).
 */
public class ReferencesBudgetsGestionnaire {

    private final SitesBudgets sites;
    private final LecturesBudgets lectures;
    private final ContexteBudgets services;

    public ReferencesBudgetsGestionnaire(SitesBudgets sites, LecturesBudgets lectures, ContexteBudgets services) {
        this.sites = sites;
        this.lectures = lectures;
        this.services = services;
    }

    @LectureComposeeBornee(borne = "les sites du tenant (au plus quelques centaines), leurs prestataires et deux lectures unitaires")
    public ReferencesBudgetsVue traiter(ReferencesBudgetsRequete requete) {
        Optional<Set<SiteId>> portee = services.portee().sites(PermissionBudget.LIRE);
        LocalDate aujourdhui = services.horloge().aujourdhui();
        List<ReferencesBudgetsVue.SiteReferenceVue> retenus = sites.sites(requete.locataire(), portee, services.portee().prestataire(),
                aujourdhui);
        Map<UUID, PrestataireSiteFinanceVue> prestataires = retenus.stream().flatMap(site -> site.prestataire().stream())
                .collect(Collectors.toMap(PrestataireSiteFinanceVue::prestataireId, Function.identity(), (premier, second) -> premier));
        ParametresBudgetVue parametres = lectures.budgets().parametres(requete.locataire()).orElse(ParametresBudgetVue.PAR_DEFAUT);
        return new ReferencesBudgetsVue(new ReferencesBudgetsVue.Calendrier(aujourdhui.getYear(), aujourdhui,
                SemaineIso.de(aujourdhui).toString()), portee.isPresent(), retenus,
                prestataires.values().stream().sorted(Comparator.comparing(PrestataireSiteFinanceVue::nom)).toList(),
                Arrays.stream(Frequence.values()).map(Frequence::name).toList(),
                new ReferencesBudgetsVue.Etat(parametres, lectures.ecritures().derniereEcriture(requete.locataire()),
                        lectures.comptables().fraicheur(requete.locataire())));
    }
}
