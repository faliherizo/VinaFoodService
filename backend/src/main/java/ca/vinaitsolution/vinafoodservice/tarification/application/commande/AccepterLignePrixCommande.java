package ca.vinaitsolution.vinafoodservice.tarification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;

/** Acceptation d'une ligne en quarantaine, sur la version lue de sa liste : son prix s'ajoute. */
public record AccepterLignePrixCommande(LocataireId locataire, ListePrixId liste, int numero, VersionAgregat versionLue, Acteur auteur) {
}
