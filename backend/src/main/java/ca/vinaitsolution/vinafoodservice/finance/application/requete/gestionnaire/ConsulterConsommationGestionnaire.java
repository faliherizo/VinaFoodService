package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.finance.application.service.ContexteBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.service.LecturesBudgets;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ConsulterConsommationRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulJourVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CumulSiteVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresBudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferencesBudgetsVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.ConsommationBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Cumuls;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Frequence;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Consommation des budgets d'un exercice (VF-22, EF-51 à EF-53 ; ADR 0104, 0159) : pour chaque site de la portée de
 * {@code finance.budget.lire}, filtré par site et prestataire, le budget approuvé, le budget au jour, l'engagé, le réalisé, le solde à
 * payer, le disponible et l'écart classé par les seuils du tenant ; leur ensemble ; et chaque période de la fréquence.
 */
public class ConsulterConsommationGestionnaire {

    private final SitesBudgets sites;
    private final LecturesBudgets lectures;
    private final ContexteBudgets services;

    public ConsulterConsommationGestionnaire(SitesBudgets sites, LecturesBudgets lectures, ContexteBudgets services) {
        this.sites = sites;
        this.lectures = lectures;
        this.services = services;
    }

    /** Site retenu, son budget de l'exercice s'il en a un. */
    private static final class SiteRetenu {

        private final ReferencesBudgetsVue.SiteReferenceVue site;
        private final Optional<BudgetExerciceVue> budget;

        SiteRetenu(ReferencesBudgetsVue.SiteReferenceVue site, Optional<BudgetExerciceVue> budget) {
            this.site = site;
            this.budget = budget;
        }

        ReferencesBudgetsVue.SiteReferenceVue site() {
            return site;
        }

        Optional<BudgetExerciceVue> budget() {
            return budget;
        }

        Optional<RepartitionBudget> approuve() {
            return budget.flatMap(BudgetExerciceVue::approuve);
        }

        Optional<UUID> prestataire() {
            return budget.map(trouve -> trouve.prestataire().prestataireId())
                    .or(() -> site.prestataire().map(PrestataireSiteFinanceVue::prestataireId));
        }
    }

    @LectureComposeeBornee(borne = "les sites de la portée (au plus quelques centaines), un budget et des cumuls par site et par jour de l’exercice")
    public ConsommationVue traiter(ConsulterConsommationRequete requete) {
        Optional<Set<SiteId>> portee = services.portee().sites(PermissionBudget.LIRE);
        LocalDate aujourdhui = services.horloge().aujourdhui();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Exercice> exercice = erreurs.champ(() -> new Exercice(requete.exercice().orElse(aujourdhui.getYear())));
        Optional<Frequence> frequence = erreurs.champ(() -> Frequence.lire(requete.filtre().frequence().orElse(Frequence.MENSUELLE.name())));
        erreurs.verifier();
        List<SiteRetenu> retenus = retenir(requete, portee, exercice.orElseThrow());
        SeuilsBudget seuils = lectures.budgets().parametres(requete.locataire()).map(ParametresBudgetVue::seuils).orElse(SeuilsBudget.PAR_DEFAUT);
        ConsommationBudget.Mesure mesure = new ConsommationBudget.Mesure(exercice.orElseThrow(), aujourdhui, seuils);
        CriteresFenetre fenetre = new CriteresFenetre(mesure.exercice().du(), mesure.exercice().au(),
                retenus.stream().map(retenu -> new SiteId(retenu.site().id())).collect(Collectors.toSet()));
        List<ConsommationVue.SiteConsommationVue> parSite = parSite(requete.locataire(), retenus, fenetre, mesure);
        ConsommationBudget.Consommation ensemble = ConsommationBudget.ensemble(parSite.stream()
                .map(ConsommationVue.SiteConsommationVue::consommation).toList(), seuils);
        return new ConsommationVue(new ConsommationVue.Mesure(mesure.exercice(), frequence.orElseThrow(), aujourdhui,
                ConsommationBudget.partEcoulee(mesure.exercice(), aujourdhui), seuils, Devise.CAD.code()), ensemble, parSite,
                periodes(requete.locataire(), retenus, fenetre, frequence.orElseThrow().periodes(mesure.exercice())));
    }

    private List<SiteRetenu> retenir(ConsulterConsommationRequete requete, Optional<Set<SiteId>> portee, Exercice exercice) {
        LocalDate jour = exercice.borner(services.horloge().aujourdhui());
        List<ReferencesBudgetsVue.SiteReferenceVue> disponibles = sites.sites(requete.locataire(), portee, jour);
        Optional<UUID> site = requete.filtre().site();
        if (site.isPresent() && disponibles.stream().noneMatch(disponible -> disponible.id().equals(site.get()))) {
            throw new SiteIntrouvable();
        }
        Map<UUID, BudgetExerciceVue> budgets = lectures.budgets().budgetsExercice(requete.locataire(), exercice).stream()
                .collect(Collectors.toMap(BudgetExerciceVue::siteId, Function.identity()));
        return disponibles.stream().filter(disponible -> site.map(disponible.id()::equals).orElse(true))
                .map(disponible -> new SiteRetenu(disponible, Optional.ofNullable(budgets.get(disponible.id()))))
                .filter(retenu -> requete.filtre().prestataire().map(prestataire -> retenu.prestataire().filter(prestataire::equals)
                        .isPresent()).orElse(true))
                .toList();
    }

    private List<ConsommationVue.SiteConsommationVue> parSite(LocataireId locataire, List<SiteRetenu> retenus, CriteresFenetre fenetre,
                                                             ConsommationBudget.Mesure mesure) {
        Map<UUID, Cumuls> cumuls = new HashMap<>();
        if (!retenus.isEmpty()) {
            for (CumulSiteVue cumul : lectures.ecritures().cumulsParSite(locataire, fenetre)) {
                cumuls.merge(cumul.siteId(), Cumuls.AUCUN.plus(cumul.nature(), cumul.somme()), Cumuls::plus);
            }
        }
        return retenus.stream().map(retenu -> new ConsommationVue.SiteConsommationVue(site(retenu),
                retenu.budget().map(BudgetExerciceVue::budgetId), retenu.budget().map(BudgetExerciceVue::etat),
                ConsommationBudget.site(retenu.approuve(), cumuls.getOrDefault(retenu.site().id(), Cumuls.AUCUN), mesure))).toList();
    }

    /** Le site, nommé par le prestataire de son budget s'il en a un, sinon par celui qui le dessert au jour. */
    private static ReferencesBudgetsVue.SiteReferenceVue site(SiteRetenu retenu) {
        ReferencesBudgetsVue.SiteReferenceVue site = retenu.site();
        return new ReferencesBudgetsVue.SiteReferenceVue(site.id(), site.code(), site.nom(),
                retenu.budget().map(BudgetExerciceVue::prestataire).or(site::prestataire));
    }

    private List<ConsommationVue.PeriodeConsommationVue> periodes(LocataireId locataire, List<SiteRetenu> retenus, CriteresFenetre fenetre,
                                                                 List<PeriodeBudget> periodes) {
        List<CumulJourVue> jours = retenus.isEmpty() ? List.of() : lectures.ecritures().cumulsParJour(locataire, fenetre);
        Exercice exercice = new Exercice(fenetre.du().getYear());
        return periodes.stream().map(periode -> {
            BigDecimal budget = retenus.stream().flatMap(retenu -> retenu.approuve().stream())
                    .map(montants -> montants.pour(exercice, periode.du(), periode.au())).reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
            Cumuls cumuls = jours.stream().filter(jour -> !jour.jour().isBefore(periode.du()) && !jour.jour().isAfter(periode.au()))
                    .reduce(Cumuls.AUCUN, (somme, jour) -> somme.plus(jour.nature(), jour.somme()), Cumuls::plus);
            return new ConsommationVue.PeriodeConsommationVue(periode, budget, cumuls.realise(), cumuls.engage());
        }).toList();
    }
}
