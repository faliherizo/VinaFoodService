package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Protection de l'administration du tenant. */
public record LireProtectionAdministrationRequete(LocataireId locataire) {
}
