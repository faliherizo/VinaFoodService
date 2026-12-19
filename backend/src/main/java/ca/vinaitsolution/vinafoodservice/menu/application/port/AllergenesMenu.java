package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.AllergeneMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Allergènes calculés des mets vus du menu (couche anticorruption vers le bottin, VF-42) : ceux de la version active de chaque recette
 * demandée (au plus 500) ; une recette sans version active est absente.
 */
public interface AllergenesMenu {

    Map<RecetteId, List<AllergeneMenuVue>> allergenes(LocataireId locataire, Set<RecetteId> recettes);
}
