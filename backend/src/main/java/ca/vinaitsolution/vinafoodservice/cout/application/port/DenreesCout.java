package ca.vinaitsolution.vinafoodservice.cout.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.DenreeCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;

import java.util.Map;
import java.util.Set;

/** Denrées du catalogue, retirées comprises, vues du coût ; une denrée inconnue est absente (couche anticorruption). */
public interface DenreesCout {

    /** Au plus 6 000 denrées : celles d'une page de 100 recettes de 60 ingrédients. */
    Map<DenreeId, DenreeCoutVue> denrees(LocataireId locataire, Set<DenreeId> denrees);
}
