package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Permissions de l'utilisateur de ce sujet dans le tenant, pour la requête en cours. */
public record ResoudrePermissionsRequete(LocataireId locataire, String sujet) {
}
