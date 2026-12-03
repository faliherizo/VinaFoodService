package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

/** Second facteur de la personne connectée. */
public record LireSecondFacteurRequete(LocataireId locataire, SujetUtilisateur sujet) {
}
