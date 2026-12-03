package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;

/** Politique annoncée avant la saisie d'un nouveau mot de passe, par une personne non connectée. */
public record LirePolitiqueMotDePasseRequete(CodeOrganisation organisation) {
}
