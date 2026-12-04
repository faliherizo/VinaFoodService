package ca.vinaitsolution.vinafoodservice.tarification.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;

/** Fiche d'un contrat. */
public record LireContratRequete(LocataireId locataire, ContratId contrat) {
}
