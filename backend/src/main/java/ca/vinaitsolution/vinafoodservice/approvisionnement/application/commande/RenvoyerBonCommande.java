package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/** Renvoie le bon en échec d'envoi sur ses seuls canaux en échec (VF-92). */
public record RenvoyerBonCommande(LocataireId locataire, CommandeId commande, VersionAgregat versionLue, Acteur auteur) {
}
