package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

/** Active le brouillon d'une recette, sur la version d'agrégat lue (ADR 0113). */
public record ActiverBrouillonCommande(LocataireId locataire, RecetteId recette, VersionAgregat versionLue, Acteur auteur) {
}
