package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.EnregistrerScenarioCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.CycleSimulable;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Simulateur;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariationsValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioEnregistreVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ScenarioSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondScenariosAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ScenarioSimulationRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.util.List;
import java.util.Optional;

/**
 * Enregistrement d'un scénario de simulation (VF-20, ADR 0151) : le cycle doit être lisible et modifiable par la personne dans sa
 * portée ; le scénario est d'abord simulé (un mets proposé inconnu ou un prix sans permission de lire les coûts est refusé comme à
 * la simulation), puis enregistré en ajout seul, au plus {@value ScenarioSimulation#PLAFOND_PAR_CYCLE} par cycle. Ses résultats
 * ne sont pas enregistrés.
 */
public class EnregistrerScenarioGestionnaire {

    private final AccesLectureCycle acces;
    private final Simulateur simulateur;
    private final ScenarioSimulationRepository scenarios;
    private final GenerateurIdentifiant generateur;

    public EnregistrerScenarioGestionnaire(AccesLectureCycle acces, Simulateur simulateur, ScenarioSimulationRepository scenarios,
                                           GenerateurIdentifiant generateur) {
        this.acces = acces;
        this.simulateur = simulateur;
        this.scenarios = scenarios;
        this.generateur = generateur;
    }

    public ScenarioEnregistreVue traiter(EnregistrerScenarioCommande commande) {
        NomScenario nom = new NomScenario(commande.saisie().nom());
        Variations variations = VariationsValidation.valider(commande.saisie().variations());
        Horizon periode = commande.saisie().periode().horizon(simulateur.horloge().aujourdhui());
        CycleSimulable cycle = CycleSimulable.lire(acces, commande.locataire(), commande.cycle(),
                List.of(PermissionMenu.LIRE.code(), PermissionMenu.ECRIRE.code())).orElseThrow(CycleIntrouvable::new);
        simulateur.simuler(commande.locataire(), cycle.demande(periode, variations), Optional.empty());
        if (scenarios.compter(commande.locataire(), commande.cycle()) >= ScenarioSimulation.PLAFOND_PAR_CYCLE) {
            throw new PlafondScenariosAtteint();
        }
        ScenarioSimulation scenario = new ScenarioSimulation(new ScenarioId(generateur.nouveau()), commande.locataire(),
                new ScenarioSimulation.Definition(commande.cycle(), nom, periode, variations),
                new Acte(commande.auteur(), simulateur.horloge().maintenant()));
        scenarios.ajouter(scenario);
        return new ScenarioEnregistreVue(scenario.id().valeur());
    }
}
