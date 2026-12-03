package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;

/** Modes de connexion offerts par une organisation (avant toute session). */
public record LireModesConnexionRequete(CodeOrganisation organisation) {
}
