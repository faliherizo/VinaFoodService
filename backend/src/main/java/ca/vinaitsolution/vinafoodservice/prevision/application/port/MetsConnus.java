package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.MetsConnuVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;

import java.util.Map;
import java.util.Set;

/**
 * Nom et type de plat des mets (couche anticorruption vers le bottin, VF-18) : ceux de la version active de leur recette ; un mets
 * inconnu, d'un autre tenant ou sans version active est absent du résultat. L'appelant borne sa demande.
 */
public interface MetsConnus {

    Map<RecetteId, MetsConnuVue> mets(LocataireId locataire, Set<RecetteId> recettes);
}
