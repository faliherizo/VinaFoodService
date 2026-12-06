package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;

import java.util.Objects;

/**
 * Appliquer au cycle les remplacements de mets d'un scénario enregistré (VF-20, ADR 0151), par la commande de composition du cycle
 * et sur la version lue.
 */
public record AppliquerScenarioCommande(LocataireId locataire, CycleId cycle, ScenarioId scenario, VersionAgregat versionLue,
                                        Acteur auteur) {

    public AppliquerScenarioCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(scenario, "scenario");
        Objects.requireNonNull(versionLue, "versionLue");
        Objects.requireNonNull(auteur, "auteur");
    }
}
