package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/** Stratégie du coût par convive à retenir (code saisi, éventuellement absent), sur la version lue des paramètres (0 : jamais fixés). */
public record RemplacerParametresCoutCommande(LocataireId locataire, String strategie, VersionAgregat versionLue, Acteur auteur) {
}
