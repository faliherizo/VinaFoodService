package ca.vinaitsolution.vinafoodservice.referentiel.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ListerTypesIdentifiantRequete(LocataireId locataire, boolean actifsSeulement) {
}
