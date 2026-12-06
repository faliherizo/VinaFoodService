package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.util.Map;
import java.util.Set;

/**
 * Type de plat des mets (couche anticorruption vers le bottin, VF-17) : celui de leur recette ; un mets inconnu, d'un autre tenant
 * ou sans version active est absent du résultat. L'appelant borne sa demande ({@value #METS_MAX} mets).
 */
public interface TypesMets {

    int METS_MAX = 1_000;

    Map<RecetteId, TypePlatId> types(LocataireId locataire, Set<RecetteId> recettes);
}
