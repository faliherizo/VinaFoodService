package ca.vinaitsolution.vinafoodservice.recette.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Denrées actives proposées pour un ingrédient, par texte du nom ou du code. */
public record RechercherDenreesRequete(LocataireId locataire, String recherche) {
}
