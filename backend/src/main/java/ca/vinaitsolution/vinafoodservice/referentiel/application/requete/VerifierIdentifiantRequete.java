package ca.vinaitsolution.vinafoodservice.referentiel.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record VerifierIdentifiantRequete(LocataireId locataire, String codeType, String valeurSaisie) {
}
