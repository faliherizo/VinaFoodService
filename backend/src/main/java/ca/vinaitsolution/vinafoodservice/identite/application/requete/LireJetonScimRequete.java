package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** État du jeton SCIM du tenant. */
public record LireJetonScimRequete(LocataireId locataire) {
}
