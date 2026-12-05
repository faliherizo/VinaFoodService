package ca.vinaitsolution.vinafoodservice.recette.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de nutrition du bottin (VF-05b, ADR 0118) : l'unité du tenant qui vaut un gramme, versionnée (ADR 0040). Sans
 * paramètres enregistrés, aucune unité n'est désignée et la valeur nutritive ne se calcule pas.
 */
public record ParametresNutrition(LocataireId locataire, Optional<UniteId> uniteMasse, Revision revision) {

    public static final String UNITE_INCONNUE = "recette.nutrition.unite-inconnue";

    public ParametresNutrition {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(uniteMasse, "uniteMasse");
        Objects.requireNonNull(revision, "revision");
    }

    public static ParametresNutrition parDefaut(LocataireId locataire) {
        return new ParametresNutrition(locataire, Optional.empty(), new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée */
    public ParametresNutrition designer(UniteId gramme, Modification modification) {
        return new ParametresNutrition(locataire, Optional.of(gramme), revision.succeder(modification));
    }
}
