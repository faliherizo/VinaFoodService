package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Révoque le jeton SCIM du tenant : le provisionnement s'arrête. Journalisée. */
public record RevoquerJetonScimCommande(LocataireId locataire) {
}
