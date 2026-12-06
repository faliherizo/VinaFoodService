package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.AppliquerScenarioCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.UniteDeTravailMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonModifiable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioNonAdmis;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ScenarioSansChangement;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ScenarioSimulationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.AdmissionRegles;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.stream.Collectors;

/**
 * Application d'un scénario enregistré au cycle réel (VF-20, ADR 0143, 0151), sur la version lue : seuls ses remplacements de mets
 * s'appliquent (présences, prix et parts restent des hypothèses), repas par repas, par la commande de composition du cycle (brouillon
 * ou retourné seulement, chaque remplacement tracé avec le nom du scénario pour motif, EF-27). Ils sont admis comme une
 * recommandation : sans violation bloquante de plus aux règles de composition du tenant. Le tout s'enregistre ensemble.
 */
public class AppliquerScenarioGestionnaire {

    private final AccesCycle acces;
    private final ScenarioSimulationRepository scenarios;
    private final Controles controles;
    private final Services services;

    /** Unité de travail et horloge. */
    public record Services(UniteDeTravailMenu unite, Horloge horloge) {

        public Services {
            Objects.requireNonNull(unite, "unite");
            Objects.requireNonNull(horloge, "horloge");
        }
    }

    public AppliquerScenarioGestionnaire(AccesCycle acces, ScenarioSimulationRepository scenarios, Controles controles,
                                         Services services) {
        this.acces = acces;
        this.scenarios = scenarios;
        this.controles = controles;
        this.services = services;
    }

    /**
     * @throws ScenarioIntrouvable    scénario inconnu, d'un autre cycle ou d'un autre tenant (404)
     * @throws CycleNonModifiable     cycle soumis ou approuvé (409)
     * @throws ScenarioSansChangement aucun remplacement ne touche le cycle tel qu'il est (409)
     * @throws ScenarioNonAdmis       une violation bloquante de plus (409)
     */
    public VersionEnregistreeVue traiter(AppliquerScenarioCommande commande) {
        return services.unite().executer(() -> appliquer(commande));
    }

    private VersionEnregistreeVue appliquer(AppliquerScenarioCommande commande) {
        CycleMenus cycle = acces.exiger(commande.locataire(), commande.cycle(), PermissionMenu.ECRIRE);
        if (!cycle.revision().version().equals(commande.versionLue())) {
            throw cycle.revision().concurrente();
        }
        ScenarioSimulation scenario = scenarios.charger(commande.locataire(), commande.cycle(), commande.scenario())
                .orElseThrow(ScenarioIntrouvable::new);
        if (!cycle.etat().estModifiable()) {
            throw new CycleNonModifiable();
        }
        SortedMap<RepasDuCycle, List<RecetteId>> changements = scenario.changements(cycle.menus(), cycle.planification().debut());
        if (changements.isEmpty()) {
            throw new ScenarioSansChangement();
        }
        admettre(cycle, scenario, changements);
        Instant le = services.horloge().maintenant();
        Optional<Motif> motif = Optional.of(new Motif(scenario.definition().nom().valeur()));
        changements.forEach((repas, choix) -> cycle.composer(repas, new ChoixRepas(choix), motif,
                new Modification(cycle.revision().version(), commande.auteur(), le)));
        acces.cycles().enregistrer(cycle, commande.versionLue());
        return new VersionEnregistreeVue(cycle.revision().version().numero());
    }

    private void admettre(CycleMenus cycle, ScenarioSimulation scenario, SortedMap<RepasDuCycle, List<RecetteId>> changements) {
        Set<RecetteId> proposes = scenario.definition().variations().remplacements().stream().map(RemplacementMets::propose)
                .collect(Collectors.toSet());
        AdmissionRegles admission = controles.admission(scenario.locataire(), new MenusDuCycleVue(cycle.site(), cycle.menus(),
                cycle.planification().debut()), scenario.definition().periode().du(), proposes);
        if (!admission.admet(ScenarioSimulation.apres(cycle.menus(), changements))) {
            throw new ScenarioNonAdmis();
        }
    }
}
