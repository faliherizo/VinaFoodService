package ca.vinaitsolution.vinafoodservice.tarification.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ListePrixId;

/** En-tête d'une liste de prix. */
public record LireListePrixRequete(LocataireId locataire, ListePrixId liste) {
}
