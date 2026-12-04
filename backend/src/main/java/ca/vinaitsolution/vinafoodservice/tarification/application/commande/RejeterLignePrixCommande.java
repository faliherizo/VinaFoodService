package ca.vinaitsolution.vinafoodservice.tarification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;

/** Rejet motivé d'une ligne en quarantaine, sur la version lue de sa liste : aucun prix. */
public record RejeterLignePrixCommande(LocataireId locataire, ListePrixId liste, int numero, String motif, VersionAgregat versionLue, Acteur auteur) {
}
