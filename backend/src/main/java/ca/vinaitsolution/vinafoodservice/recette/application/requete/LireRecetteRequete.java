package ca.vinaitsolution.vinafoodservice.recette.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

/** Fiche d'une recette et l'historique de ses versions. */
public record LireRecetteRequete(LocataireId locataire, RecetteId recette) {
}
