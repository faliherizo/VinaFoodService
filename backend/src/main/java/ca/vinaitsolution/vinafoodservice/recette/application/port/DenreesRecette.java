package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeNutritive;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Denrées du catalogue vues du bottin (couche anticorruption vers le port publié {@code RepertoireDenrees}). */
public interface DenreesRecette {

    /** Denrées connues parmi ces identifiants, retirées comprises, indexées par identifiant. */
    Map<UUID, DenreeIngredientVue> denrees(LocataireId locataire, Set<UUID> identifiants);

    /** Denrées connues parmi ces identifiants, avec leurs conversions et leurs valeurs nutritives (VF-05b), indexées par identifiant. */
    Map<UUID, DenreeNutritive> denreesNutritives(LocataireId locataire, Set<UUID> identifiants);

    /** Identifiants des denrées qui déclarent cet allergène, même en traces. */
    Set<UUID> contenantAllergene(LocataireId locataire, AllergeneId allergene);

    /** Au plus 20 denrées actives dont le nom ou le code contient le texte. */
    List<DenreeIngredientVue> rechercher(LocataireId locataire, String texte);
}
