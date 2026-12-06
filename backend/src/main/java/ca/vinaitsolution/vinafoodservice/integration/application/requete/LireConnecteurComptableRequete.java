package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Connecteur financier du tenant, sa santé et la fraîcheur des données (VF-27). */
public record LireConnecteurComptableRequete(LocataireId locataire) {
}
