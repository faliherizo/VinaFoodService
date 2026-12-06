package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CompositionRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Map;
import java.util.Set;

/**
 * Compositions prévues des versions actives des recettes servies (couche anticorruption vers le bottin) ; une recette inconnue ou
 * sans version active est absente.
 */
public interface RecettesServies {

    Map<RecetteId, CompositionRecette> compositions(LocataireId locataire, Set<RecetteId> recettes);
}
