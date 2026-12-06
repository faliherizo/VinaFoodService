package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Réception d'une commande envoyée visible de l'utilisateur. */
public record LireReceptionRequete(LocataireId locataire, CommandeId commande) {
}
