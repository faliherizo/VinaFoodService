package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/** Comparer côte à côte {@value #MINIMUM} à {@value #MAXIMUM} scénarios distincts d'un cycle, recalculés (VF-20). */
public record ComparerScenariosRequete(LocataireId locataire, CycleId cycle, List<ScenarioId> scenarios) {

    public static final int MINIMUM = 2;
    public static final int MAXIMUM = 3;
    public static final String NOMBRE_INVALIDE = "menu.simulation.comparaison-invalide";

    public ComparerScenariosRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        scenarios = List.copyOf(scenarios);
        if (scenarios.size() < MINIMUM || scenarios.size() > MAXIMUM || new HashSet<>(scenarios).size() < scenarios.size()) {
            throw ValidationEchouee.surLeChamp("ids", NOMBRE_INVALIDE);
        }
    }
}
