package ca.vinaitsolution.vinafoodservice.configuration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Complément d'aide d'un écran du tenant. */
public record LireComplementAideRequete(LocataireId locataire, String cle) {
}
