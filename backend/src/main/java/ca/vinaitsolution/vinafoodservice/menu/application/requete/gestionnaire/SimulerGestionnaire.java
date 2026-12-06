package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.menu.application.requete.SimulerRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.CycleSimulable;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Simulateur;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariationsValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SimulationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.util.List;
import java.util.Optional;

/**
 * Simulation d'un scénario sur un cycle (VF-20, EF-28 ; ADR 0104, 0151), calculée à la lecture : rien n'est écrit. Vide si le cycle
 * est inconnu, d'un autre tenant ou hors de la portée de lecture.
 */
public class SimulerGestionnaire {

    private final AccesLectureCycle acces;
    private final Simulateur simulateur;

    public SimulerGestionnaire(AccesLectureCycle acces, Simulateur simulateur) {
        this.acces = acces;
        this.simulateur = simulateur;
    }

    public Optional<SimulationVue> traiter(SimulerRequete requete) {
        Variations variations = VariationsValidation.valider(requete.variations());
        Horizon periode = requete.periode().horizon(simulateur.horloge().aujourdhui());
        return CycleSimulable.lire(acces, requete.locataire(), requete.cycle(), List.of(PermissionMenu.LIRE.code()))
                .map(cycle -> simulateur.simuler(requete.locataire(), cycle.demande(periode, variations), Optional.empty()));
    }
}
