package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Une commande et ses lignes. */
public record LireCommandeRequete(LocataireId locataire, CommandeId commande) {
}
