package ca.vinaitsolution.vinafoodservice.menu.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DonneesSimulation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatSimule;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomScenario;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RemplacementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Scénario de simulation enregistré d'un cycle (VF-20, EF-28 ; ADR 0151), en ajout seul : nom, période, variations, auteur et
 * instant. Ses résultats ne sont pas enregistrés : ils se recalculent à la lecture sur les données du moment. Seuls ses
 * remplacements de mets peuvent s'appliquer au cycle, par la commande de composition du cycle.
 */
public final class ScenarioSimulation {

    /** Scénarios enregistrés au plus par cycle. */
    public static final int PLAFOND_PAR_CYCLE = 50;

    private final ScenarioId id;
    private final LocataireId locataire;
    private final Definition definition;
    private final Acte creation;

    /** Cycle, nom, période et variations du scénario. */
    public record Definition(CycleId cycle, NomScenario nom, Horizon periode, Variations variations) {

        public Definition {
            Objects.requireNonNull(cycle, "cycle");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(periode, "periode");
            Objects.requireNonNull(variations, "variations");
        }
    }

    public ScenarioSimulation(ScenarioId id, LocataireId locataire, Definition definition, Acte creation) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        this.definition = Objects.requireNonNull(definition, "definition");
        this.creation = Objects.requireNonNull(creation, "creation");
    }

    /**
     * Repas du cycle dont les choix changent quand on applique les remplacements du scénario à sa période, avec leurs nouveaux choix ;
     * vide si aucun remplacement ne touche le cycle tel qu'il est.
     */
    public SortedMap<RepasDuCycle, List<RecetteId>> changements(MenusCycle menus, LocalDate debut) {
        EtatSimule etat = EtatSimule.initial(new DonneesSimulation.Cycle(menus, debut, definition.periode()));
        for (RemplacementMets remplacement : definition.variations().remplacements()) {
            etat = etat.avec(remplacement);
        }
        SortedMap<RepasDuCycle, List<RecetteId>> changements = new TreeMap<>();
        etat.choix().forEach((repas, choix) -> {
            if (!choix.equals(menus.choix(repas.repas()))) {
                changements.put(repas.repas(), choix);
            }
        });
        return changements;
    }

    /** Les menus du cycle après ces changements : ce que l'admission par les règles contrôle. */
    public static MenusCycle apres(MenusCycle menus, Map<RepasDuCycle, List<RecetteId>> changements) {
        SortedMap<RepasDuCycle, List<RecetteId>> repas = new TreeMap<>(menus.repas());
        repas.putAll(changements);
        return new MenusCycle(menus.duree(), menus.joursException(), repas);
    }

    public ScenarioId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Definition definition() {
        return definition;
    }

    public Acte creation() {
        return creation;
    }
}
