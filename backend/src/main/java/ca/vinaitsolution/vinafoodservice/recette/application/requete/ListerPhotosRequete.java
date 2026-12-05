package ca.vinaitsolution.vinafoodservice.recette.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

/** Photographies d'une recette, par rang. */
public record ListerPhotosRequete(LocataireId locataire, RecetteId recette) {
}
