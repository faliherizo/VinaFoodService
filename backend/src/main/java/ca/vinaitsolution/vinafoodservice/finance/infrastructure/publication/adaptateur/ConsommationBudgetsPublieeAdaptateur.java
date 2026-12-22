package ca.vinaitsolution.vinafoodservice.finance.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.port.BudgetsLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ConsommationBudgetsPubliee;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationBudgetPublieeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.service.AttributionEcritures;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresBudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ConsommationBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Consommation publiée des budgets (VF-41, ADR 0169) : budgets approuvés de l'exercice du jour, cumuls du journal de tous les sites
 * demandés en une lecture, mesure par le service de domaine de l'écran des budgets ({@link ConsommationBudget}). Une transaction en
 * lecture seule pour l'ensemble (lecture cohérente). Pour une personne rattachée à un prestataire (ADR 0195), lue dans la portée de la
 * requête et non auprès de l'appelant, que l'indicateur, les alertes et les avis ne peuvent donc pas oublier : ses seuls budgets
 * approuvés, et les seules écritures que leurs périodes couvrent.
 */
@Component
public class ConsommationBudgetsPublieeAdaptateur implements ConsommationBudgetsPubliee {

    private final BudgetsLecture budgets;
    private final EcrituresLecture ecritures;
    private final PorteeUtilisateur portee;

    public ConsommationBudgetsPublieeAdaptateur(BudgetsLecture budgets, EcrituresLecture ecritures, PorteeUtilisateur portee) {
        this.budgets = budgets;
        this.ecritures = ecritures;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites : budgets de l'exercice et cumuls du journal en une lecture chacun")
    public List<ConsommationBudgetPublieeVue> consommations(LocataireId locataire, Set<UUID> sites, LocalDate jour) {
        if (sites.size() > SITES_MAX) {
            throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par lecture");
        }
        Exercice exercice = Exercice.de(jour);
        Optional<UUID> prestataire = portee.prestataireRattache();
        Map<UUID, List<BudgetExerciceVue>> approuves = budgets.budgetsExercice(locataire, exercice).stream()
                .filter(budget -> sites.contains(budget.siteId()) && budget.approuve().isPresent())
                .filter(budget -> prestataire.map(budget.prestataire().prestataireId()::equals).orElse(true))
                .collect(Collectors.groupingBy(BudgetExerciceVue::siteId, LinkedHashMap::new, Collectors.toList()));
        if (approuves.isEmpty()) {
            return List.of();
        }
        SeuilsBudget seuils = budgets.parametres(locataire).map(ParametresBudgetVue::seuils).orElse(SeuilsBudget.PAR_DEFAUT);
        ConsommationBudget.Mesure mesure = new ConsommationBudget.Mesure(exercice, jour, seuils);
        CriteresFenetre fenetre = new CriteresFenetre(exercice.du(), exercice.au(), approuves.keySet().stream().map(SiteId::new)
                .collect(Collectors.toSet()));
        Map<UUID, Cumuls> cumuls = prestataire.isPresent() ? attribues(locataire, fenetre, approuves) : cumuls(locataire, fenetre);
        return approuves.values().stream().map(duSite -> vue(enVigueur(duSite, jour), ConsommationBudget.site(duSite.stream()
                .flatMap(budget -> budget.servis().stream()).toList(), cumuls.getOrDefault(duSite.getFirst().siteId(), Cumuls.AUCUN),
                mesure), exercice)).toList();
    }

    /** Le budget dont la période couvre le jour, sinon le dernier du site ; le site, lui, est mesuré sur la somme de ses budgets. */
    private static BudgetExerciceVue enVigueur(List<BudgetExerciceVue> duSite, LocalDate jour) {
        return duSite.stream().filter(budget -> budget.periode().contient(jour)).findFirst().orElse(duSite.getLast());
    }

    private Map<UUID, Cumuls> cumuls(LocataireId locataire, CriteresFenetre fenetre) {
        Map<UUID, Cumuls> parSite = new HashMap<>();
        for (CumulSiteVue cumul : ecritures.cumulsParSite(locataire, fenetre)) {
            parSite.merge(cumul.siteId(), Cumuls.AUCUN.plus(cumul.nature(), cumul.somme()), Cumuls::plus);
        }
        return parSite;
    }

    /** Part d'un prestataire : les cumuls de chaque jour qu'un de ses budgets du site couvre (attribution de VF-45). */
    private Map<UUID, Cumuls> attribues(LocataireId locataire, CriteresFenetre fenetre, Map<UUID, List<BudgetExerciceVue>> siens) {
        Map<UUID, List<CumulSiteJourVue>> parSite = ecritures.cumulsParSiteEtJour(locataire, fenetre).stream()
                .collect(Collectors.groupingBy(CumulSiteJourVue::siteId));
        Map<UUID, Cumuls> attribues = new HashMap<>();
        siens.forEach((site, duSite) -> attribues.put(site, AttributionEcritures.attribuer(duSite, parSite.getOrDefault(site, List.of()))
                .attribue()));
        return attribues;
    }

    private static ConsommationBudgetPublieeVue vue(BudgetExerciceVue budget, ConsommationBudget.Consommation consommation,
                                                    Exercice exercice) {
        return new ConsommationBudgetPublieeVue(budget.siteId(), budget.budgetId(), exercice.annee(),
                new ConsommationBudgetPublieeVue.Montants(consommation.budgetAnnuel(), consommation.budgetAuJour(),
                        consommation.cumuls().realise(), consommation.cumuls().engage(), consommation.disponible()), consommation.ecart());
    }
}
