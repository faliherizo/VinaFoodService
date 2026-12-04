package ca.vinaitsolution.vinafoodservice.recette.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

/** Ouvre un brouillon, copie de la version active, sur la version d'agrégat lue (ADR 0113). */
public record OuvrirVersionCommande(LocataireId locataire, RecetteId recette, VersionAgregat versionLue, Acteur auteur) {
}
