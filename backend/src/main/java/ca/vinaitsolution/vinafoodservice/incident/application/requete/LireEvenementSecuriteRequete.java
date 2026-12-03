package ca.vinaitsolution.vinafoodservice.incident.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record LireEvenementSecuriteRequete(LocataireId locataire, String evenement) {
}
