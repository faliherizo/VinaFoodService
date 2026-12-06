package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.menu.application.critere.CriteresCycles;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ReemploisSiteRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Recommandeur;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ReemploisVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SurplusMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueReemploiSurplus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionProposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReemploiIntrouvable;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Réemploi des surplus utilisables d'un site un jour (EF-48, registre des surplus) : la dernière décision enregistrée l'emporte ;
 * sinon la stratégie {@code reemploi-surplus} est appliquée au cycle en cours du site (le dernier approuvé commencé ce jour-là, à
 * défaut le dernier commencé) sur l'horizon par défaut ; sans proposition, le surplus est à congeler avant sa date limite. Vide si le
 * site est hors de la portée de lecture des menus.
 */
public class ReemploisSiteGestionnaire {

    /** Cycles du site examinés pour trouver le cycle en cours, au plus (les plus récents). */
    static final int CYCLES_EXAMINES = 20;

    private final AccesLectureCycle acces;
    private final Recommandeur recommandeur;

    public ReemploisSiteGestionnaire(AccesLectureCycle acces, Recommandeur recommandeur) {
        this.acces = acces;
        this.recommandeur = recommandeur;
    }

    public Optional<ReemploisVue> traiter(ReemploisSiteRequete requete) {
        if (!acces.portee().autorise(PermissionMenu.LIRE.code(), requete.site().valeur().toString())) {
            return Optional.empty();
        }
        List<SurplusMenuVue> surplus = recommandeur.sources().production().surplus().utilisables(requete.locataire(), requete.site(), requete.jour());
        Map<UUID, DecisionRecommandationVue> decisions = surplus.isEmpty() ? Map.of() : recommandeur.decisions()
                .reemplois(requete.locataire(), surplus.stream().map(SurplusMenuVue::id).collect(Collectors.toSet()));
        Optional<UUID> cycle = cycleEnCours(requete);
        Recommandations recommandations = cycle.filter(id -> decisions.size() < surplus.size())
                .flatMap(id -> recommander(requete, new CycleId(id))).orElseGet(() -> new Recommandations(List.of(), List.of(), List.of()));
        return Optional.of(new ReemploisVue(requete.jour(), cycle, surplus.stream()
                .map(vue -> reemploi(vue, decisions, recommandations)).toList()));
    }

    private Optional<UUID> cycleEnCours(ReemploisSiteRequete requete) {
        List<CycleVue> commences = acces.lecture().cycles(requete.locataire(),
                        new CriteresCycles(Optional.of(Set.of(requete.site().valeur()))), new Pagination(1, CYCLES_EXAMINES)).elements()
                .stream().filter(vue -> !vue.debut().isAfter(requete.jour()))
                .sorted(Comparator.comparing(CycleVue::debut).reversed()).toList();
        return commences.stream().filter(vue -> EtatCycle.APPROUVE.name().equals(vue.etat())).findFirst()
                .or(() -> commences.stream().findFirst()).map(CycleVue::id);
    }

    private Optional<Recommandations> recommander(ReemploisSiteRequete requete, CycleId cycle) {
        return acces.lecture().menus(requete.locataire(), cycle).map(menus -> recommandeur.recommander(requete.locataire(), cycle, menus,
                new Recommandeur.Demande(PolitiqueReemploiSurplus.CODE, new Horizon(requete.jour(), Horizon.PAR_DEFAUT)))
                .recommandations());
    }

    private static ReemploisVue.Reemploi reemploi(SurplusMenuVue surplus, Map<UUID, DecisionRecommandationVue> decisions,
                                                  Recommandations recommandations) {
        DecisionRecommandationVue decision = decisions.get(surplus.id());
        if (decision != null) {
            String etat = DecisionProposition.ACCEPTEE.name().equals(decision.decision()) ? "ACCEPTE" : "REFUSE";
            return new ReemploisVue.Reemploi(surplus.id(), etat, Optional.of(new ReemploisVue.Service(decision.repas().date(),
                    decision.repas().jour(), decision.repas().typeRepasId())), decision.mets().remplaceId(), Optional.empty());
        }
        return recommandations.propositions().stream().filter(proposition -> proposition.surplus().filter(surplus.id()::equals).isPresent())
                .findFirst().map(proposition -> propose(surplus, proposition)).orElseGet(() -> aucun(surplus, recommandations));
    }

    private static ReemploisVue.Reemploi propose(SurplusMenuVue surplus, Proposition proposition) {
        return new ReemploisVue.Reemploi(surplus.id(), "PROPOSE", Optional.of(new ReemploisVue.Service(proposition.repas().date(),
                proposition.repas().repas().jour(), proposition.repas().repas().typeRepas().valeur())),
                proposition.remplace().map(recette -> recette.valeur()), Optional.empty());
    }

    private static ReemploisVue.Reemploi aucun(SurplusMenuVue surplus, Recommandations recommandations) {
        Map<UUID, LocalDate> limites = recommandations.introuvables().stream()
                .collect(Collectors.toMap(ReemploiIntrouvable::surplus, ReemploiIntrouvable::congelerAvant, (premiere, seconde) -> premiere));
        return new ReemploisVue.Reemploi(surplus.id(), "AUCUN", Optional.empty(), Optional.empty(),
                Optional.of(limites.getOrDefault(surplus.id(), surplus.utiliserAuPlusTard())));
    }
}
